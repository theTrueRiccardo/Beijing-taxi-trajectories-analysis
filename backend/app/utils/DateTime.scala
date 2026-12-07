package utils;
case class DateTime(date: String, time: String) extends Serializable {
  val dateParts = date.split("-")
  val year = dateParts(0).toInt
  val month = dateParts(1).toInt
  val day = dateParts(2).toInt
  val timeParts = time.split(":")
  val hours = timeParts(0).toInt
  val minutes = timeParts(1).toInt
  val seconds = timeParts(2).toInt

  def advanceToNextHourReturningMinutes(): (DateTime, Double) = {
    val minutesToReturn = 60 - minutes
    val newHours = (hours + 1) % 24;
    val newMinutes = 0
    val newSeconds = 0
    val newTime = newHours + ":" + newMinutes + ":" + newSeconds;
    var newDate = ""
    // PRE: the month or the year never has to be advanced
    if (newHours == 0) {
      val newDay = day + 1;
      newDate = s"$year-$month-$newDay": String
    } else newDate = date
    return (new DateTime(newDate, newTime), minutesToReturn)
  }

  def timeDifferenceMinutes(nextDateTime: DateTime): Double = {
    // PRE: year and month never change between the dates in the detections
    var previousDateTime = new DateTime(date, time)
    var elapsed = 0.0
    while (
      previousDateTime.day < nextDateTime.day || previousDateTime.hours < nextDateTime.hours
    ) {
      val advancement =
        previousDateTime.advanceToNextHourReturningMinutes()
      previousDateTime = advancement._1
      elapsed = elapsed + advancement._2
    }
    elapsed = elapsed + (nextDateTime.minutes - previousDateTime.minutes)
    return elapsed
  }

}
