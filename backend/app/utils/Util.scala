package utils;
import models._
import scala.math._
import java.time.LocalDateTime
object Util extends Serializable {

  def parseDetection(line: String): Detection = {
    val fields = line.split(",")
    val id = fields(0).toInt
    val dateTimeString = fields(1)
    val dateTimeParts = dateTimeString.split(" ")
    val date = dateTimeParts(0)
    val time = dateTimeParts(1)
    val dateTime = LocalDateTime.parse(s"$date" + s"t$time")
    val longitude = fields(2).toDouble
    val latitude = fields(3).toDouble
    val coordinate = new Coordinate(longitude, latitude)
    val detection = new Detection(id, dateTime, coordinate)
    return detection
  }

  def haversine(c1: Coordinate, c2: Coordinate): Double = {
    var R = 6371; // Radius of the earth in km
    var dLat = deg2rad(c2.latitude - c1.latitude); // deg2rad below
    var dLon = deg2rad(c2.longitude - c1.longitude);
    var a =
      sin(dLat / 2) * sin(dLat / 2) +
        cos(deg2rad(c1.latitude)) * cos(deg2rad(c2.latitude)) *
        sin(dLon / 2) * sin(dLon / 2);
    var c = 2 * atan2(sqrt(a), sqrt(1 - a));
    var d = R * c; // Distance in km
    return d;
  }

  def deg2rad(deg: Double): Double = {
    return deg * (Pi / 180)
  }

  def minutesBetween(before: DateTime, after: DateTime): Double = {
    return before.timeDifferenceMinutes(after)
  }

}
