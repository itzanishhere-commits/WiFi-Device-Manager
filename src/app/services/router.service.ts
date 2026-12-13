import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ConnectedDevice, DashboardResponse, NetworkAlert } from '../models/device.model';

@Injectable({
  providedIn: 'root'
})
export class RouterService {
  private baseUrl = 'http://localhost:8080/api/router';

  constructor(private http: HttpClient) {}

  getDashboardData(): Observable<DashboardResponse> {
    return this.http.get<DashboardResponse>(`${this.baseUrl}/dashboard`);
  }

  triggerScan(): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/scan`, {});
  }

  blockDevice(id: number): Observable<ConnectedDevice> {
    return this.http.post<ConnectedDevice>(`${this.baseUrl}/devices/${id}/block`, {});
  }

  unblockDevice(id: number): Observable<ConnectedDevice> {
    return this.http.post<ConnectedDevice>(`${this.baseUrl}/devices/${id}/unblock`, {});
  }

  toggleTrust(id: number, trusted: boolean): Observable<ConnectedDevice> {
    return this.http.post<ConnectedDevice>(`${this.baseUrl}/devices/${id}/trust`, { trusted });
  }

  renameDevice(id: number, name: string): Observable<ConnectedDevice> {
    return this.http.put<ConnectedDevice>(`${this.baseUrl}/devices/${id}/rename`, { name });
  }

  setDataLimit(id: number, limitMb: number): Observable<ConnectedDevice> {
    return this.http.put<ConnectedDevice>(`${this.baseUrl}/devices/${id}/limit`, { limitMb });
  }

  toggleNightLock(enabled: boolean): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/night-lock`, {
      enabled,
      startHour: 23,
      endHour: 6
    });
  }

  resetStats(): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/reset-stats`, {});
  }

  getAlerts(): Observable<NetworkAlert[]> {
    return this.http.get<NetworkAlert[]>(`${this.baseUrl}/alerts`);
  }

  markAlertsRead(): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/alerts/read`, {});
  }

  // --- NEW METHODS FOR ACTIVITY LOGS & USAGE SUMMARY ---
  getDeviceLogs(macAddress: string): Observable<any[]> {
    const encodedMac = encodeURIComponent(macAddress);
    return this.http.get<any[]>(`${this.baseUrl}/devices/${encodedMac}/logs`);
  }

  getDeviceUsageSummary(macAddress: string): Observable<any[]> {
    const encodedMac = encodeURIComponent(macAddress);
    return this.http.get<any[]>(`${this.baseUrl}/devices/${encodedMac}/usage-summary`);
  }
}
