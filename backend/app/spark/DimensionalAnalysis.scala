package spark;
import utils._
import org.apache.spark.SparkContext
import scala.collection.mutable.ArrayBuffer
import scala.math._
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

  def dimensionalQuery(
      userDimensions: List[String]
  ): Array[(List[Object], Int)] = { // to be reviewed
    val userDimensionsRangesSorted = sortedDimensionRanges(
      userDimensions
    )
    val userDimensionsSorted = userDimensionsRangesSorted.map(x => x._1)
    val userRangesSorted = userDimensionsRangesSorted.map(x => x._2)
    // Cycle all subsets of dimensions, excluding the empty set
    var number = 1
    while (number < (pow(2, dimensions.length)).asInstanceOf[Int]) {
      val bitString: String = (number).toBinaryString
      var paddedBitString: String = bitString
      if (bitString.length < 4) {
        var zeros = ""
        for (i <- 1 to 4 - bitString.length) zeros = s"0$zeros"
        paddedBitString = s"$zeros$bitString"
      }
      val queryDimensionsSubset = new ArrayBuffer[String]()
      for (index <- 0 until paddedBitString.length) {
        if (paddedBitString.charAt(index) == '1') {
          queryDimensionsSubset += this.dimensions(index)
        }
      }
      if (queryDimensionsSubset sameElements userDimensionsSorted) {
        println(
          s"matched dimensions: $queryDimensionsSubset---$userDimensionsSorted"
        )
        // x.getClass.getDeclaredMethod(accessor).invoke(x) = x.accessor
        // [x,y)
        val dim0 = queryDimensionsSubset(0)
        val accessor0 = dimensionAccessors(dim0)
        val width0 = userRangesSorted(0)
        if (width0 == -1)
          return rdd
            .map(detection =>
              (
                List(
                  detection.getClass
                    .getDeclaredMethod(accessor0)
                    .invoke(detection)
                ),
                1
              )
            )
            .reduceByKey(_ + _)
            .collect()
        else {
          var max = null: Bound; var min = null: Bound;
          var isTime = false
          if (timeRanges.contains(dim0)) {
            max = new Bound(timeRanges(dim0)._1)
            min = new Bound(timeRanges(dim0)._2)
            isTime = true
          } else {
            max = new Bound(numericRanges(dim0)._1)
            min = new Bound(numericRanges(dim0)._2)
          }
          var lb = new Bound(min.value)
          var ub = lb + width0
          val buckets = new ArrayBuffer[(List[Object], Int)]();
          rdd.cache()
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
              val category0 = s"da $lb a $ub"
              val counts = rdd
                .filter(x =>
                  new Bound(
                    x.getClass.getDeclaredMethod(accessor0).invoke(x)
                  ) >= lb &&
                    new Bound(
                      x.getClass.getDeclaredMethod(accessor0).invoke(x)
                    ) < ub
                )
                .map(x => (List(category0), 1))
                .reduceByKey(_ + _)
                .collect()
              if (counts.length != 0) buckets += (counts(0))
              else buckets += ((List(category0), 0))
              lb = ub
              ub = ub + width0
            }
          }
          return buckets.toArray
        }
      }
      number += 1
    }
    // dummy
    return (Array((List(1, 2, 3), 1), (List(4, 5, 6), 13)))
      .asInstanceOf[Array[(List[Object], Int)]]
  }

//the input is a list of dimension and scale, in pairs (e.g. dim1, scale1, dim2, scale2, ...)
//the even position in the array always contains a dimension
//The method returns a list of pairs (dimension, scale) sorted lexicographically by dimension
  def sortedDimensionRanges(
      input: List[String]
  ): ArrayBuffer[(String, Double)] = {
    val pairs = new ArrayBuffer[(String, Double)]
    for (i <- 0 until input.length - 1) {
      if (i % 2 == 0) {
        pairs += ((input(i), input(i + 1).toDouble))
      }
    }
    val result = pairs.sortBy(x => x._1)
    return result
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
