package spark;
import org.apache.spark.sql.SparkSession
import models._
import utils._
import com.google.inject.Singleton

@Singleton
class Dao {
  val dataset = sys.env
    .get("DATASET")
    .get
    .replaceAll("\\\\", "/") // Should be some file on your system
  val spark = SparkSession
    .builder()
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
  def values(): Unit = {
    this.perTaxiAnalysis.values()
  }

  def validateDimensionalQuery(
      dimension: String,
      range: Option[Double]
  ): Option[String] = {
    return this.dimensionalAnalysis.validateQuery(dimension, range)
  }

  def dimensionalAnalysis(
      dimension: String,
      range: Option[Double]
  ): Array[(List[Object], Int)] = {
    return this.dimensionalAnalysis.dimensionalQuery(dimension, range)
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
