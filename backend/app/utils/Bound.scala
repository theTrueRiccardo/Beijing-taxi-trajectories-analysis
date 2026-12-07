package utils
import scala.reflect.ClassTag
import java.time.LocalTime
import java.time.temporal.ChronoUnit
class Bound(var value: Any) extends Serializable {
  var isTime = false
  var numericValue = 0.0
  var timeValue = ""
  if (value.getClass().getName().equals("java.lang.String")) {
    isTime = true
    timeValue = value.asInstanceOf[String]
  } else {
    isTime = false
    numericValue = value.asInstanceOf[Double].toDouble
  }

  def +(width: Double): Bound = {
    if (isTime) {
      val newTime = LocalTime
        .parse(timeValue)
        .plus(width.toLong, ChronoUnit.HOURS)
      var newTimeValue = ""
      if (newTime.getHour() == 0) newTimeValue = "23:59:59"
      else newTimeValue = newTime.toString()
      new Bound(newTimeValue)
    } else {
      val newNumericValue = numericValue + width
      new Bound(newNumericValue)
    }
  }

  def <(other: Bound): Boolean = {
    if (isTime) {
      val mine = LocalTime.parse(timeValue)
      val theirs = LocalTime.parse(other.timeValue)
      val comparison = mine.compareTo(theirs)
      if (comparison < 0) return true
      return false
    } else {
      return numericValue < other.numericValue
    }
  }

  def >=(other: Bound): Boolean = {
    if (isTime) {
      // println(timeValue)
      val mine = LocalTime.parse(timeValue)
      val theirs = LocalTime.parse(other.timeValue)
      val comparison = mine.compareTo(theirs)
      if (comparison >= 0) return true
      return false
    } else {
      return numericValue >= other.numericValue
    }
  }

  override def toString(): String = {
    if (isTime) return timeValue
    return numericValue.toString
  }
}
