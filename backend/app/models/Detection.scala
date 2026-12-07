package models;
import utils._
import java.time.LocalDateTime
case class Detection(
    val id: Int,
    val dateTime: LocalDateTime,
    val coordinate: Coordinate
) extends Serializable {
  def time(): String = {
    dateTime.toLocalTime().toString()
  }
  def date(): String = {
    dateTime.toLocalDate().toString()
  }
  def longitude(): Double = {
    coordinate.longitude
  }
  def latitude(): Double = {
    coordinate.latitude
  }
}
