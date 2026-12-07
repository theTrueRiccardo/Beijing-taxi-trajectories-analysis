package spark
import org.apache.spark.sql.SparkSession
import org.apache.spark.SparkContext
import org.apache.spark.SparkConf
import org.apache.spark.rdd.RDD
import models._
import utils._
import scala.io._
import scala.util.control.Breaks._
import org.apache.spark.mllib.rdd.RDDFunctions._
import java.time.temporal.ChronoUnit

class TrajectoryMining(sparkContext: SparkContext) {
  val taxiFiles = (sys.env
    .get("DATASET")
    .get
    .replaceAll("\\\\", "/")) + "/dataset/dataset.txt"
  val rdd = sparkContext.textFile(taxiFiles).map(x => Util.parseDetection(x))

  /*
    def extractRules() = {
        //first day only
        val rdd1 = rdd.filter(x => x.date=="2008-02-02")
        //group by time, every 5 min
        var max=new Bound("23:59:59")
        var min=new Bound("00:00:00")
        var lb=new Bound(min.value)
        var ub=lb+width0
    }
   */

}
