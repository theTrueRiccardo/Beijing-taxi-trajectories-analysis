package spark;
import org.apache.spark.sql.SparkSession
import org.apache.spark.SparkContext
import org.apache.spark.SparkConf
import org.apache.spark.rdd.RDD
import models._
import utils._
import scala.io._
import scala.math._
import scala.util.control.Breaks._
import org.apache.spark.mllib.rdd.RDDFunctions._
import java.time.temporal.ChronoUnit
import java.nio.file.Paths

class PerTaxiAnalysis(sparkContext: SparkContext) extends Serializable {

  val taxiFilesFolder = (sys.env.get("DATASET").get.replaceAll("\\\\", "/"))
  val taxiCostPerKm = 3.08

  def profile(id: Int): TaxiProfile = {
    val taxi =
      sparkContext.textFile(Paths.get(taxiFilesFolder, s"$id.txt").toString)
    val detections = taxi
      .map(x => Util.parseDetection(x))
      .filter(x =>
        x.latitude >= 35.0 && x.latitude <= 44.0
          && x.longitude >= 115 && x.longitude <= 118
      )
    val dayNightComparison = this.dayNightComparison(id, detections)
    val totalDetections = dayNightComparison._1
    val dayDetections = dayNightComparison._2
    val nightDetections = dayNightComparison._3
    val dayNightComparisonMsg = dayNightComparison._4
    val detectionsPerTimeSlot =
      this.detectionsPerTimeSlot(id, detections)
    val times = taxiTimes(detections)
    var activeTime = times._1
    var idleTime = times._2
    val route = this.route(id, detections)
    val visits = placeVisits(detections)
    val km = kmTravelled(detections)
    val yuan = km * taxiCostPerKm
    return TaxiProfile(
      totalDetections,
      dayDetections,
      nightDetections,
      dayNightComparisonMsg,
      detectionsPerTimeSlot,
      activeTime,
      idleTime,
      route,
      visits,
      km,
      yuan
    )
  }

  // total, day, night, msg
  def dayNightComparison(
      id: Int,
      detections: RDD[Detection]
  ): (Long, Long, Long, String) = {
    val totalDetections = detections.count
    val dayDetections = detections
      .filter(x => x.dateTime.getHour() >= 7 && x.dateTime.getHour() < 20)
      .count
    val nightDetections = totalDetections - dayDetections
    if (dayDetections > nightDetections) {
      return (
        totalDetections,
        dayDetections,
        nightDetections,
        s"the taxi with id: $id works mainly during the day; day: $dayDetections, night: $nightDetections."
      )
    }
    if (dayDetections < nightDetections) {
      return (
        totalDetections,
        dayDetections,
        nightDetections,
        s"the taxi with id: $id works mainly during the night; day: $dayDetections, night: $nightDetections."
      )
    }
    return (
      totalDetections,
      dayDetections,
      nightDetections,
      s"the taxi with id: $id works equally during the day and the night; day: $dayDetections, night: $nightDetections."
    )
  }

  // the time slot labels are values of the JSON response: kept unchanged
  def detectionsPerTimeSlot(
      id: Int,
      detections: RDD[Detection]
  ): Array[(String, Int)] = {
    return detections
      .map(x =>
        (
          if (x.dateTime.getHour() >= 0 && x.dateTime.getHour() < 6)
            "notte"
          else if (x.dateTime.getHour() >= 6 && x.dateTime.getHour() < 15)
            "giorno"
          else if (x.dateTime.getHour() >= 15 && x.dateTime.getHour() < 19)
            "pomeriggio"
          else "sera",
          1
        )
      )
      .reduceByKey(_ + _)
      .collect
  }

  def route(
      id: Int,
      detections: RDD[Detection]
  ): Array[(String, List[Coordinate])] = {
    return detections
      .map(x =>
        (
          x.dateTime.getDayOfMonth() + "/" + x.dateTime.getMonthValue() +
            "/" + x.dateTime.getYear(),
          List(x.coordinate)
        )
      )
      .reduceByKey(_ ::: _)
      .collect
  }

  def taxiTimes(detections: RDD[Detection]): (Double, Double) = {
    val idleTime = detections
      .sliding(2)
      .map(x =>
        if (x(0).coordinate == x(1).coordinate)
          x(0).dateTime.until(x(1).dateTime, ChronoUnit.MINUTES).toDouble
        else 0.0
      )
      .reduce((x, y) => x + y)
    val totalTime = detections
      .sliding(2)
      .map { case Array(x, y) =>
        x.dateTime.until(y.dateTime, ChronoUnit.MINUTES).toDouble
      }
      .reduce((x, y) => x + y)
    val activeTime = totalTime - idleTime
    // println(s"declarative method = $activeTime, $idleTime")
    return (activeTime, idleTime)
  }

  // the place names are values of the JSON response: kept unchanged
  def placeVisits(detections: RDD[Detection]): Array[(String, Int)] = {
    val latitudeTolerance = 0.0005
    val longitudeTolerance = 0.08
    detections
      .map(x =>
        if (
          x.latitude >= (39.8966 - latitudeTolerance) && x.latitude <= (39.9081 + latitudeTolerance) &&
          x.longitude >= (116.3788 - longitudeTolerance) && x.longitude <= (116.4042 + longitudeTolerance)
        ) ("Piazza Tiananmen", 1)
        else if (
          x.latitude >= (39.9107 - latitudeTolerance) && x.latitude <= (39.9221 + latitudeTolerance) &&
          x.longitude >= (116.378 - longitudeTolerance) && x.longitude <= (116.4035 + longitudeTolerance)
        ) ("Città Proibita", 1)
        else if (
          x.latitude >= (39.9159 - latitudeTolerance) && x.latitude <= (39.937 + latitudeTolerance) &&
          x.longitude >= (116.3571 - longitudeTolerance) && x.longitude <= (116.408 + longitudeTolerance)
        ) ("Parco Beihai", 1)
        else if (
          x.latitude >= (39.8693 - latitudeTolerance) && x.latitude <= (39.8904 + latitudeTolerance) &&
          x.longitude >= (116.3787 - longitudeTolerance) && x.longitude <= (116.4296 + longitudeTolerance)
        ) ("Tempio del Cielo", 1)
        else if (
          x.latitude >= (39.88271 - latitudeTolerance) && x.latitude <= (39.88535 + latitudeTolerance) &&
          x.longitude >= (116.36062 - longitudeTolerance) && x.longitude <= (116.36698 + longitudeTolerance)
        ) ("Tempio Fayuan", 1)
        else if (
          x.latitude >= (31.4894 - latitudeTolerance) && x.latitude <= (31.5363 + latitudeTolerance) &&
          x.longitude >= (117.155 - longitudeTolerance) && x.longitude <= (117.2568 + longitudeTolerance)
        ) ("Hutong", 1)
        else if (
          x.latitude >= (39.36026 - latitudeTolerance) && x.latitude <= (39.36558 + latitudeTolerance) &&
          x.longitude >= (115.33327 - longitudeTolerance) && x.longitude <= (115.346 + longitudeTolerance)
        ) ("Tomba Ming", 1)
        else if (
          x.latitude >= (39.92178 - latitudeTolerance) && x.latitude <= (39.92705 + latitudeTolerance) &&
          x.longitude >= (116.38402 - longitudeTolerance) && x.longitude <= (116.39675 + longitudeTolerance)
        ) ("Parco Jingshan", 1)
        else ("Altro", 1)
      )
      .reduceByKey(_ + _)
      .collect
  }

  def kmTravelled(detections: RDD[Detection]): Double = {
    detections
      .map(x => x.coordinate)
      .sliding(2)
      .map { case Array(x, y) => Util.haversine(x, y) }
      .reduce((x, y) => x + y)
  }

  def values() {
    var result = " "
    for (i <- 1100 until 1300) {
      if (i != 173 && i != 202) {
        val taxiProfile = profile(i)
        val km = taxiProfile.km
        val activeTime = taxiProfile.activeTime
        val idleTime = taxiProfile.idleTime
        println(s"$km $activeTime $idleTime")

      }

    }
  }

}
