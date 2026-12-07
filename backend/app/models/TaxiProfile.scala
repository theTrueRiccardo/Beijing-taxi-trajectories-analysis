package models
import utils._
case class TaxiProfile(
    val totalDetections: Long,
    val dayDetections: Long,
    val nightDetections: Long,
    val dayNightComparisonMsg: String,
    val detectionsPerTimeSlot: Array[(String, Int)],
    val activeTime: Double,
    val idleTime: Double,
    val route: Array[(String, List[Coordinate])],
    val visits: Array[(String, Int)],
    val km: Double,
    val yuan: Double
) extends Serializable
