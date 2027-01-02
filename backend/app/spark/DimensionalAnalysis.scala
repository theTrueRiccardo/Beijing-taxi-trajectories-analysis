package spark;
import utils._
import models.Detection
import models.barchart.{Bar, BarChart}
import org.apache.spark.SparkContext
import scala.collection.mutable.ArrayBuffer
import scala.math._
import java.time.LocalTime
import java.nio.file.{Files, Paths}
import org.slf4j.LoggerFactory
import scala.io.Source
import scala.jdk.CollectionConverters._
import util.control.Breaks._

class DimensionalAnalysis(sparkContext: SparkContext) {

  val taxiFiles = (sys.env
    .get("DATASET")
    .get
    .replaceAll("\\\\", "/"))
  private val logger = LoggerFactory.getLogger("application")

  // One directory listing on the driver; files are then split round-robin into
  // one group per partition and each task reads its files with plain Java IO.
  // This avoids the per-file overhead of Hadoop's textFile (listing, block
  // locations, record readers, .crc checks), which dominates on slow mounts.
  private val files: Array[String] = {
    val stream = Files.list(Paths.get(taxiFiles))
    try
      stream.iterator.asScala
        .filter(Files.isRegularFile(_))
        .map(_.toString)
        .toArray
        .sorted
    finally stream.close()
  }
  private val partitions = sparkContext.defaultParallelism * 2
  private val fileGroups: Seq[Seq[String]] =
    (0 until partitions).map(p => files.indices.filter(_ % partitions == p).map(files))

  // Sample raw lines before parsing, so only ~DATASET_FRACTION of them is parsed.
  val rdd = sparkContext
    .parallelize(fileGroups, partitions)
    .flatMap(group =>
      group.iterator.flatMap { path =>
        val src = Source.fromFile(path, "UTF-8")
        try src.getLines().filter(_.trim.nonEmpty).toVector
        finally src.close()
      }
    )
    .map(Util.parseDetection)
    .cache();

  @volatile private var materialized = false

  // Materializes the cache once, logging how long it takes.
  private def ensureMaterialized(): Unit = synchronized {
    if (!materialized) {
      val start = System.nanoTime()
      val count = rdd.count()
      logger.info(
        s"Dimensional analysis RDD materialized: ${files.length} files, $count sampled detections, ${(System.nanoTime() - start) / 1000000} ms"
      )
      materialized = true
    }
  }

  val numericRanges = Map(
    "latitudine" -> (44.0, 35.0),
    "longitudine" -> (118.0, 115.0)
  )
  val timeRanges = Map("ora" -> ("23:59:59", "00:00:00"))

  // Returns one bar per bucket (label, number of detections in it).
  // Without scale (or for "data") every distinct value is its own bucket.
  // With scale, buckets are [lb, ub) of width scale (hours for "ora").
  def dimensionalQueryV2(
      dimension: String,
      scale: Option[String] = None
  ): BarChart = {
    ensureMaterialized()
    val width = scale.map(_.toDouble).filter(_ > 0)

    if (width.isEmpty || dimension == "data") {
      val key: Detection => String = dimension match {
        case "data"        => d => d.date()
        case "ora"         => d => d.time()
        case "latitudine"  => d => d.latitude.toString
        case "longitudine" => d => d.longitude.toString
      }
      val bars = rdd
        .map(d => (key(d), 1))
        .reduceByKey(_ + _)
        .sortByKey()
        .collect()
        .map { case (label, count) => Bar(label, count) }
      return BarChart(bars.toList)
    }

    // every dimension is mapped to a number: seconds of the day for "ora"
    val (value, lo, hi, w, label): (
        Detection => Double,
        Double,
        Double,
        Double,
        Double => String
    ) = dimension match {
      case "ora" =>
        (
          d => LocalTime.parse(d.time()).toSecondOfDay.toDouble,
          0.0,
          86400.0,
          width.get * 3600,
          s =>
            if (s >= 86400) "23:59:59"
            else LocalTime.ofSecondOfDay(s.toLong).toString
        )
      case "latitudine" | "longitudine" =>
        val (max, min) = numericRanges(dimension)
        val get: Detection => Double =
          if (dimension == "latitudine") _.latitude else _.longitude
        (get, min, max, width.get, _.toString)
    }

    val bucketCount = ceil((hi - lo) / w).toInt
    val counts = rdd
      .map(value)
      .filter(v => v >= lo && v < hi)
      .map(v => (scala.math.min(((v - lo) / w).toInt, bucketCount - 1), 1))
      .reduceByKey(_ + _)
      .collectAsMap()

    val bars = (0 until bucketCount).map { i =>
      val lb = lo + i * w
      val ub = lb + w
      Bar(s"da ${label(lb)} a ${label(ub)}", counts.getOrElse(i, 0))
    }
    BarChart(bars.toList)
  }

}
