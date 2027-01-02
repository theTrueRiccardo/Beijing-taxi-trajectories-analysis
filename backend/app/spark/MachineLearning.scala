package spark
import java.time.temporal.ChronoUnit
import utils._
import org.apache.spark.sql.SparkSession
import org.apache.spark.ml.feature.VectorAssembler
import org.apache.spark.ml.clustering.KMeans
import org.apache.spark.ml.evaluation.ClusteringEvaluator
import org.apache.spark.rdd.RDD
import models.Detection

class MachineLearning(
    srcRdd: RDD[Array[Detection]],
    perTaxiAnalysis: PerTaxiAnalysis
) {

  def cluster(): String = {
    // one datapoint per taxi: (idleTime, activeTime, kmTraveled)
    val datapoints: RDD[(Double, Double, Double)] = srcRdd
      .map(detections => detections.filter(MachineLearning.inBeijing))
      .filter(detections => detections.length >= 2)
      .map(MachineLearning.features)

    val dataset = new VectorAssembler()
      .setInputCols(Array("idleTime", "activeTime", "kmTraveled"))
      .setOutputCol("features")
      .transform(
        SparkSession.active
          .createDataFrame(datapoints)
          .toDF("idleTime", "activeTime", "kmTraveled")
      )

    val kmeans = new KMeans().setK(3).setSeed(1L)
    val model = kmeans.fit(dataset)

    val predictions = model.transform(dataset)

    val evaluator = new ClusteringEvaluator()

    val silhouette = evaluator.evaluate(predictions)
    println(s"Silhouette with squared euclidean distance = $silhouette")

    println("Cluster Centers: ")
    model.clusterCenters.foreach(println)

    var result: String = " "
    model.clusterCenters.foreach(x => result = result + x + "|")
    return result
  }

}

// Kept outside the class so that the closures shipped to the executors
// do not capture the (non serializable) MachineLearning instance.
object MachineLearning {

  // same bounding box used by PerTaxiAnalysis.profile
  def inBeijing(d: Detection): Boolean =
    d.latitude >= 35.0 && d.latitude <= 44.0 &&
      d.longitude >= 115 && d.longitude <= 118

  // Single pass over consecutive detections of one taxi, with the same
  // semantics as PerTaxiAnalysis.taxiTimes and PerTaxiAnalysis.kmTravelled:
  // idle = minutes between two detections at the same coordinate,
  // active = total minutes - idle, km = sum of haversine distances.
  def features(detections: Array[Detection]): (Double, Double, Double) = {
    var idleTime = 0.0
    var totalTime = 0.0
    var kmTraveled = 0.0
    for (i <- 1 until detections.length) {
      val prev = detections(i - 1)
      val curr = detections(i)
      val minutes =
        prev.dateTime.until(curr.dateTime, ChronoUnit.MINUTES).toDouble
      totalTime += minutes
      if (prev.coordinate == curr.coordinate) idleTime += minutes
      kmTraveled += Util.haversine(prev.coordinate, curr.coordinate)
    }
    (idleTime, totalTime - idleTime, kmTraveled)
  }
}
