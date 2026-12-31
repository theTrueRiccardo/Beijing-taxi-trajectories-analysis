package spark;
import utils._
import org.apache.spark.SparkContext
import scala.collection.mutable.ArrayBuffer
import java.time.LocalTime
import util.control.Breaks._

class DimensionalAnalysis(sparkContext: SparkContext) {

  val SEED = 3172635;
  val DATASET_FRACTION = 0.01

  val taxiFiles = (sys.env
    .get("DATASET")
    .get
    .replaceAll("\\\\", "/"))
  val rdd = sparkContext
    .wholeTextFiles(taxiFiles)
    .flatMap { case (_, contentOfFile) => contentOfFile.split("\\r?\\n") }
    .filter(line => line.trim.nonEmpty)
    .map(x => Util.parseDetection(x))
    .sample(false, DATASET_FRACTION, SEED)
    .cache();
  // these dimensions are sorted lexicographically
  // (they are the dimension names received from the API, kept unchanged)
  val dimensions = Array("data", "latitudine", "longitudine", "ora")
  // API dimension name -> Detection accessor method invoked via reflection
  val dimensionAccessors = Map(
    "data" -> "date",
    "latitudine" -> "latitude",
    "longitudine" -> "longitude",
    "ora" -> "time"
  )
  val numericRanges = Map(
    "latitudine" -> (44.0, 35.0),
    "longitudine" -> (118.0, 115.0)
  )
  val timeRanges = Map("ora" -> ("23:59:59", "00:00:00"))

  // Returns an error message if the query is not valid, None otherwise
  def validateQuery(
      dimension: String,
      range: Option[Double]
  ): Option[String] = {
    if (!dimensionAccessors.contains(dimension))
      return Some(
        s"unknown dimension '$dimension', allowed values: ${dimensions.mkString(", ")}"
      )
    range match {
      case None => None
      case Some(_)
          if !timeRanges.contains(dimension) &&
            !numericRanges.contains(dimension) =>
        Some(s"dimension '$dimension' does not support a range")
      // time buckets are whole hours and must fit exactly in a day
      case Some(width)
          if timeRanges.contains(dimension) &&
            !(width >= 1 && width.isWhole && 24 % width == 0) =>
        Some("range must be a whole number of hours that divides 24")
      case Some(width) if !(width > 0) =>
        Some("range must be greater than 0")
      case _ => None
    }
  }

  // Counts the detections grouped by the given dimension: by distinct value when
  // no range is given, otherwise by buckets as wide as the range
  def dimensionalQuery(
      dimension: String,
      range: Option[Double]
  ): Array[(List[Object], Int)] = {
    val accessor = dimensionAccessors(dimension)
    if (range.isEmpty)
      return rdd
        .map(detection =>
          (
            List(
              detection.getClass
                .getDeclaredMethod(accessor)
                .invoke(detection)
            ),
            1
          )
        )
        .reduceByKey(_ + _)
        .collect()

    val width = range.get
    val (max, min) = dimensionMaxMin(dimension)
    val isTime = timeRanges.contains(dimension)
    var lb = new Bound(min.value)
    var ub = lb + width
    val buckets = new ArrayBuffer[(List[Object], Int)]();
    var midnightsEncountered = 0
    breakable {
      while (lb < max) {
        if (isTime) {
          if (LocalTime.parse(lb.timeValue).getHour() == 0)
            midnightsEncountered = midnightsEncountered + 1
          if (midnightsEncountered == 2) break()
        }
        println(s"lb=$lb   ub=$ub   max=$max")
        // the category label is part of the JSON response keys: kept unchanged
        val category = s"da $lb a $ub"
        // immutable copies, so that the Spark closure does not capture the vars
        val from = lb
        val to = ub
        val count = rdd
          .filter { x =>
            val value =
              new Bound(x.getClass.getDeclaredMethod(accessor).invoke(x))
            value >= from && value < to
          }
          .count()
          .toInt
        buckets += ((List(category), count))
        lb = ub
        ub = ub + width
      }
    }
    return buckets.toArray
  }

  def dimensionMaxMin(dim: String): (Bound, Bound) = {
    var max = null: Bound; var min = null: Bound;
    if (timeRanges.contains(dim)) {
      max = new Bound(timeRanges(dim)._1)
      min = new Bound(timeRanges(dim)._2)
    } else {
      max = new Bound(numericRanges(dim)._1)
      min = new Bound(numericRanges(dim)._2)
    }
    return (max, min)
  }

}
