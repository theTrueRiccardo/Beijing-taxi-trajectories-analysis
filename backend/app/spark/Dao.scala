package spark;
import org.apache.spark.sql.SparkSession
import models._
import models.barchart.BarChart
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
}
