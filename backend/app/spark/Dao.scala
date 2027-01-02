package spark;
import org.apache.spark.sql.SparkSession
import models._
import models.barchart.BarChart
import utils._
import com.google.inject.Singleton
import org.apache.spark.rdd.RDD
import org.apache.spark.SparkContext
import java.nio.file.Paths
import java.nio.file.Files
import scala.jdk.CollectionConverters._
import scala.io.Source

@Singleton
class Dao {
  val dataset = sys.env
    .get("DATASET")
    .get
  val spark = SparkSession
    .builder()
    .appName("Simple Application")
    .config("spark.master", "local[*]")
    .getOrCreate()
  private val rdd: RDD[Array[Detection]] = computeTaxisRDD(dataset, spark.sparkContext)
  val perTaxiAnalysis = new PerTaxiAnalysis(spark.sparkContext)
  val dimensionalAnalysis = new DimensionalAnalysis(rdd)
  val machineLearning =
    new MachineLearning(rdd, perTaxiAnalysis)



  def taxiProfile(id: Int): TaxiProfile = {
    return this.perTaxiAnalysis.profile(id)
  }

  def dimensionalAnalysis(
      dimension: String,
      scale: Option[Double]
  ): BarChart = {
    return this.dimensionalAnalysis.dimensionalQueryV2(
      dimension,
      scale.map(_.toString)
    )
  }

  def cluster(): String = {
    return this.machineLearning.cluster()
  }

  private def computeTaxisRDD(taxisDirectory: String, sparkContext: SparkContext): RDD[Array[Detection]] = {
    // One directory listing on the driver; files are then split round-robin into
  // one group per partition and each task reads its files with plain Java IO.
  // This avoids the per-file overhead of Hadoop's textFile (listing, block
  // locations, record readers, .crc checks), which dominates on slow mounts.
  val files: Array[String] = {
    val stream = Files.list(Paths.get(taxisDirectory))
    try
      stream.iterator.asScala
        .filter(Files.isRegularFile(_))
        .map(_.toString)
        .toArray
        .sorted
    finally stream.close()
  }
  val partitions: Int = sparkContext.defaultParallelism * 2
  val fileGroups: Seq[Seq[String]] =
    (0 until partitions).map(p => files.indices.filter(_ % partitions == p).map(files))

  return sparkContext
    .parallelize(fileGroups, partitions)
      //from a file group, we get N arrays
    .flatMap(fileGroup =>
      fileGroup.iterator.map { path =>
        val src = Source.fromFile(path, "UTF-8")
        try src.getLines().filter(_.trim.nonEmpty).map(Util.parseDetection).toArray
        finally src.close()
      }
    ).cache();
  }
}
