import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { finalize, Observable, of, pipe, share, tap } from 'rxjs';
import { environment } from 'src/environments/environment';

@Injectable({
  providedIn: 'root'
})
export class DimensionalAnalysisService {
  private cache: JSON | undefined;
  private cachedObservable?: Observable<JSON> ;
  private parameter? : string ;
  private range? : string ;
  private apiServerUrl = environment.apiBaseUrl;

  constructor(private http : HttpClient) { }

  public getAnalysis(dimension : string , scale? : string): Observable<JSON> {
    let observable: Observable<JSON>;
    if (this.cache && this.parameter == dimension && this.range == scale) {
    observable = of(this.cache);
    }  else if (this.cachedObservable && this.parameter == dimension && this.range == scale) {
    observable = this.cachedObservable;
    } else {
    let params = new HttpParams().set('dimension', dimension);
    if (scale) {
      params = params.set('scale', scale);
    }
    this.cachedObservable = this.http.get<JSON>(`${this.apiServerUrl}/analisiDimensionale`, { params })
      .pipe(
        tap(res => this.cache = res),
        share(),
        finalize(() => this.cachedObservable = of() )
      );
    observable = this.cachedObservable;
    }
  return observable;
  }

}
