package spark
import org.apache.spark.SparkContext
import org.apache.spark._
import org.apache.spark.ml.classification.LogisticRegression
import org.apache.spark.ml.linalg.Vector
import org.apache.spark.ml.param.ParamMap
import utils._
import org.apache.spark.sql.{Row, SparkSession}
import org.apache.spark.sql.functions.{when, _}
import org.apache.spark.ml.evaluation.MulticlassClassificationEvaluator
import org.apache.spark.ml.feature.VectorAssembler
import org.apache.spark.ml.classification.LogisticRegressionModel

import org.apache.spark.ml.clustering.KMeans
import org.apache.spark.ml.evaluation.ClusteringEvaluator

class MachineLearning(
    sparkContext: SparkContext,
    sparkSession: SparkSession,
    perTaxiAnalysis: PerTaxiAnalysis
) {

  def cluster(): String = {
    val data = sparkContext.textFile("../../kmeans_data.txt")
    val ds = data.map(s => s.split(' ').map(_.toDouble)).cache()
    val ds1 = ds.map(x => (x(0), x(1), x(2))).collect()
    // val ds1 = sparkContext.broadCast(ds)
    var ds2 = Seq((1, ml.linalg.Vectors.dense(647.1955736966862, 8716.0, 45.0)))

    for (i <- 1 until ds1.length) {
      val y = (i + 1, ml.linalg.Vectors.dense(ds1(i)._1, ds1(i)._2, ds1(i)._3))

      ds2 = ds2 :+ y
    }

    val dataset = sparkSession.createDataFrame(ds2).toDF("label", "features")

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
