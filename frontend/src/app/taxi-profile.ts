import { Coordinate } from "./coordinate";

// Field names mirror the backend JSON response and must not be renamed.
export interface TaxiProfile {

  rilevazioniTotali : Number,
  rilevazioniGiorno : Number,
  rilevazioniNotte : Number,
  msgConfrontoGiornoNotte : String,
  numeroRilevazioniPerFasciaOraria : Array<[ String, Number]>,
  tempoAttivo : Number,
  tempoFermo : Number,
  percorso : Array< [ String, Array<Coordinate>] >
  visite : Array<[String, Number]>,
  km : Number,
  yuan : Number

}
