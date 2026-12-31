import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { finalize, Observable, of, pipe, share, tap } from 'rxjs';
import { environment } from 'src/environments/environment';

@Injectable({
  providedIn: 'root'
})
export class DimensionalAnalysisService {
  private cache: JSON | undefined;
  private cachedObservable?: Observable<JSON> ;
  private parameter? : String ;
  private range? : String ;
  private apiServerUrl = environment.apiBaseUrl;

  constructor(private http : HttpClient) { }

  public getAnalysis(dimension : String , scale : String): Observable<JSON> {
    let observable: Observable<JSON>;
    if (this.cache && this.parameter == dimension && this.range == scale) {
    observable = of(this.cache);
    }  else if (this.cachedObservable && this.parameter == dimension && this.range == scale) {
    observable = this.cachedObservable;
    } else {
    this.cachedObservable = this.http.get<JSON>(`${this.apiServerUrl}/analisiDimensionale?dim=${dimension}&dim=${scale}`)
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
