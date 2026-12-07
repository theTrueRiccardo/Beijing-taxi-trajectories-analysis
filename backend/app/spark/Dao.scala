package spark;
import org.apache.spark.sql.SparkSession
import org.apache.spark.SparkContext
import org.apache.spark.SparkConf
import models._
import utils._
import com.google.inject.Singleton

@Singleton
class Dao {
  val dataset = sys.env
    .get("DATASET")
    .get
    .replaceAll("\\\\", "/") // Should be some file on your system
  val spark = SparkSession.builder
    .appName("Simple Application")
    .config("spark.master", "local[*]")
    .getOrCreate()
  val perTaxiAnalysis = new PerTaxiAnalysis(spark.sparkContext)
  val dimensionalAnalysis = new DimensionalAnalysis(spark.sparkContext)
  val machineLearning =
    new MachineLearning(spark.sparkContext, spark, perTaxiAnalysis)
  val logData = spark.sparkContext.textFile(dataset).cache()

  def taxiProfile(id: Int): TaxiProfile = {
    return this.perTaxiAnalysis.profile(id)
  }
  def values() {
    this.perTaxiAnalysis.values
  }

  def dimensionalAnalysis(
      dimensions: List[String]
  ): Array[(List[Object], Int)] = {
    return this.dimensionalAnalysis.dimensionalQuery(dimensions)
  }

  def pipeline(): Metrics = {
    return this.machineLearning.pipeline()
  }

  def classify(longitude: Double, latitude: Double): Int = {
    return this.machineLearning.classify(longitude, latitude)
  }

  def testML(): List[String] = {
    return this.machineLearning.testML()
  }

  def cluster(): String = {
    return this.machineLearning.cluster()
  }
}
