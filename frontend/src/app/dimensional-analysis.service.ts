import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { finalize, Observable, of, pipe, share, tap } from 'rxjs';
import { environment } from 'src/environments/environment';
import { BarChart } from './bar-chart';

@Injectable({
  providedIn: 'root'
})
export class DimensionalAnalysisService {
  private cache: BarChart | undefined;
  private cachedObservable?: Observable<BarChart> ;
  private parameter? : string ;
  private range? : string ;
  private apiServerUrl = environment.apiBaseUrl;

  constructor(private http : HttpClient) { }

  public getAnalysis(dimension : string , scale? : string): Observable<BarChart> {
    let observable: Observable<BarChart>;
    if (this.cache && this.parameter == dimension && this.range == scale) {
    observable = of(this.cache);
    }  else if (this.cachedObservable && this.parameter == dimension && this.range == scale) {
    observable = this.cachedObservable;
    } else {
    let params = new HttpParams().set('dimension', dimension);
    if (scale) {
      params = params.set('scale', scale);
    }
    this.cachedObservable = this.http.get<BarChart>(`${this.apiServerUrl}/analisiDimensionale`, { params })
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
