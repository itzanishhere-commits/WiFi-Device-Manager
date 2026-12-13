export interface ConnectedDevice {
  id: number;
  macAddress: string;
  ipAddress: string;
  deviceName: string;
  deviceType: string;
  vendor: string;
  trusted: boolean;
  online: boolean;
  blocked: boolean;
  downloadMb: number;
  uploadMb: number;
  currentDownSpeedKbps: number;
  currentUpSpeedKbps: number;
  dataLimitMb: number;
  latencyMs: number;
  firstSeen: string;
  lastSeen: string;
  disconnectedAt: string;
  onlineDuration: string;
}

export interface NetworkAlert {
  id: number;
  alertType: string;
  macAddress: string;
  deviceName: string;
  message: string;
  acknowledged: boolean;
  createdAt: string;
}

export interface DashboardResponse {
  gatewayOnline: boolean;
  gatewayPingMs: number;
  internetOnline: boolean;
  internetPingMs: number;
  nightLockEnabled: boolean;
  totalDevices: number;
  onlineDevices: number;
  blockedDevices: number;
  totalDownloadMb: number;
  totalUploadMb: number;
  liveDownSpeedKbps: number;
  liveUpSpeedKbps: number;
  unreadAlerts: number;
  devices: ConnectedDevice[];
}
