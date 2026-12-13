import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  private baseUrl = 'http://localhost:8080/api/test';

  constructor(private http: HttpClient) {}

  // GET request to check backend connection
  pingBackend(): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/ping`);
  }

  // POST request to send text to backend
  sendEcho(message: string): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/echo`, { message });
  }
}
