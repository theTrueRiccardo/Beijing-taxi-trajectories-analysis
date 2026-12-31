package controllers

import javax.inject._
import play.api.mvc._
import play.api.libs.json._
import spark._
import models._
import utils._

@Singleton
class SparkController @Inject() (
    val controllerComponents: ControllerComponents,
    val dao: Dao
) extends BaseController {

  // Maps the English field names to the JSON keys expected by the frontend,
  // so that the API contract is unchanged.
  private def jsonKeys(fieldToKey: (String, String)*) =
    JsonConfiguration(JsonNaming(fieldToKey.toMap.withDefault(identity)))

  implicit val coordinateJson: OFormat[Coordinate] = Json
    .configured(
      jsonKeys("longitude" -> "longitudine", "latitude" -> "latitudine")
    )
    .format[Coordinate]
  implicit val dateTimeJson: OFormat[DateTime] = Json
    .configured(jsonKeys("date" -> "data", "time" -> "ora"))
    .format[DateTime]
  implicit val detectionJson: OFormat[Detection] = Json
    .configured(
      jsonKeys("dateTime" -> "dataOrario", "coordinate" -> "coordinata")
    )
    .format[Detection]
  implicit val taxiProfileJson: OFormat[TaxiProfile] = Json
    .configured(
      jsonKeys(
        "totalDetections" -> "rilevazioniTotali",
        "dayDetections" -> "rilevazioniGiorno",
        "nightDetections" -> "rilevazioniNotte",
        "dayNightComparisonMsg" -> "msgConfrontoGiornoNotte",
        "detectionsPerTimeSlot" -> "numeroRilevazioniPerFasciaOraria",
        "activeTime" -> "tempoAttivo",
        "idleTime" -> "tempoFermo",
        "route" -> "percorso",
        "visits" -> "visite"
      )
    )
    .format[TaxiProfile]
  implicit val metricsJson: OFormat[Metrics] = Json.format[Metrics]
  implicit val aggregateJson: Writes[Array[(List[Object], Int)]] =
    new Writes[Array[(List[Object], Int)]] {
      def writes(aggr: Array[(List[Object], Int)]): JsObject = {
        var json = Json.obj()
        for (i <- 0 until aggr.length) {
          json = json + ("" + aggr(i)._1 -> JsNumber(aggr(i)._2))
        }
        return json
      }
    }

  def testML(): Action[AnyContent] = Action {
    val result = dao.testML()
    Ok(Json.toJson(result))
  }

  def pipeline(): Action[AnyContent] = Action {
    val result = dao.pipeline()
    Ok(Json.toJson(result))
  }

  def taxiProfile(id: Int): Action[AnyContent] = Action {
    val result = dao.taxiProfile(id)
    Ok(Json.toJson(result))
  }

  def dimensionalAnalysis(
      dimension: String,
      range: Option[Double]
  ): Action[AnyContent] = Action {
    dao.validateDimensionalQuery(dimension, range) match {
      case Some(error) => BadRequest(Json.obj("error" -> error))
      case None =>
        val result = dao.dimensionalAnalysis(dimension, range)
        Ok(Json.toJson(result))
    }
  }

  def classify(longitude: Double, latitude: Double): Action[AnyContent] =
    Action {
      val result = dao.classify(longitude, latitude)
      Ok(Json.toJson(result))
    }

  def cluster(): Action[AnyContent] = Action {
    val result = dao.cluster()
    Ok(Json.toJson(result))
  }

  def values(): Action[AnyContent] = Action {
    dao.values()
    Ok(Json.toJson("hello"))
  }

}
