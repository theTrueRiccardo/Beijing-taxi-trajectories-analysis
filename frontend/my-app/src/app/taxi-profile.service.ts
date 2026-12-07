import { TaxiProfile } from './taxi-profile';
import { Injectable } from '@angular/core';
import { environment } from 'src/environments/environment';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class TaxiProfileService {

  private apiServerUrl = environment.apiBaseUrl;

  constructor(private http : HttpClient) { }

  public getProfile(id : Number ): Observable<TaxiProfile> {
    return this.http.get<TaxiProfile>(`${this.apiServerUrl}/schedaTaxi/${id}`);
  }

}
