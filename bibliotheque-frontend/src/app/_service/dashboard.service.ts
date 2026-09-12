import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { SILENT_ERROR_HEADER } from '../_model/api-error';
import { DashboardStats } from '../_model/dashboard';

@Injectable({
  providedIn: 'root'
})
export class DashboardService {

  private baseURL = `${environment.apiUrl}admin/dashboard/stats`;

  constructor(private httpClient: HttpClient) { }

  getStats(): Observable<DashboardStats> {
    const headers = new HttpHeaders({ [SILENT_ERROR_HEADER]: 'true' });
    return this.httpClient.get<DashboardStats>(this.baseURL, { headers });
  }
}
