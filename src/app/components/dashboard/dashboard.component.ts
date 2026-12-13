import { Component, OnInit, OnDestroy } from '@angular/core';
import { RouterService } from '../../services/router.service';
import { ConnectedDevice, DashboardResponse, NetworkAlert } from '../../models/device.model';

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.css']
})
export class DashboardComponent implements OnInit, OnDestroy {
  dashboardData: DashboardResponse = {
    gatewayOnline: true,
    gatewayPingMs: 0,
    internetOnline: true,
    internetPingMs: 0,
    nightLockEnabled: false,
    totalDevices: 0,
    onlineDevices: 0,
    blockedDevices: 0,
    totalDownloadMb: 0,
    totalUploadMb: 0,
    liveDownSpeedKbps: 0,
    liveUpSpeedKbps: 0,
    unreadAlerts: 0,
    devices: []
  };

  alerts: NetworkAlert[] = [];
  showAlerts = false;
  searchTerm = '';
  filterStatus = 'ALL';
  isScanning = false;
  errorMessage = '';
  private refreshInterval: any;

  constructor(private routerService: RouterService) {}

  ngOnInit() {
    this.loadDashboard();
    this.loadAlerts();
    // Auto-refresh every 5 seconds to match backend live speed scanner
    this.refreshInterval = setInterval(() => {
      this.loadDashboard();
      if (this.showAlerts) {
        this.loadAlerts();
      }
    }, 5000);
  }

  ngOnDestroy() {
    if (this.refreshInterval) {
      clearInterval(this.refreshInterval);
    }
  }

  loadDashboard() {
    this.routerService.getDashboardData().subscribe(
      (data) => {
        this.dashboardData = data;
        this.errorMessage = '';
      },
      (err) => {
        this.errorMessage = 'Lost connection to Spring Boot backend (port 8080).';
        console.error(err);
      }
    );
  }

  loadAlerts() {
    this.routerService.getAlerts().subscribe(
      (list) => this.alerts = list,
      (err) => console.error(err)
    );
  }

  toggleAlertsPanel() {
    this.showAlerts = !this.showAlerts;
    if (this.showAlerts) {
      this.loadAlerts();
    }
  }

  markAllRead() {
    this.routerService.markAlertsRead().subscribe(() => {
      this.dashboardData.unreadAlerts = 0;
      this.loadAlerts();
    });
  }

  scanNow() {
    this.isScanning = true;
    this.routerService.triggerScan().subscribe(
      () => {
        this.loadDashboard();
        this.loadAlerts();
        this.isScanning = false;
      },
      (err) => {
        this.isScanning = false;
        console.error(err);
      }
    );
  }

  toggleNightLock() {
    const nextState = !this.dashboardData.nightLockEnabled;
    this.routerService.toggleNightLock(nextState).subscribe(
      (res) => {
        this.dashboardData.nightLockEnabled = res.nightLockEnabled;
        this.loadDashboard();
      },
      (err) => console.error(err)
    );
  }

  

  resetDataStats() {
    if (confirm('Reset Download & Upload counters for all devices to 0 MB?')) {
      this.routerService.resetStats().subscribe(() => this.loadDashboard());
    }
  }

  toggleTrust(device: ConnectedDevice) {
    this.routerService.toggleTrust(device.id, !device.trusted).subscribe(
      (updated) => {
        device.trusted = updated.trusted;
        device.blocked = updated.blocked;
        this.loadDashboard();
      },
      (err) => console.error(err)
    );
  }

  toggleBlock(device: ConnectedDevice) {
    if (!device.blocked && device.trusted) {
      alert('This device is marked as Trusted (VIP). Click the ★ icon first to remove VIP protection before blocking.');
      return;
    }

    const action$ = device.blocked
      ? this.routerService.unblockDevice(device.id)
      : this.routerService.blockDevice(device.id);

    action$.subscribe(
      (updatedDevice) => {
        device.blocked = updatedDevice.blocked;
        this.loadDashboard();
      },
      (err) => console.error('Failed to update block status:', err)
    );
  }

  renameDevice(device: ConnectedDevice) {
    const newName = prompt('Enter a custom name for this device:', device.deviceName);
    if (newName && newName.trim() !== '') {
      this.routerService.renameDevice(device.id, newName.trim()).subscribe(
        (updated) => device.deviceName = updated.deviceName,
        (err) => console.error('Rename failed:', err)
      );
    }
  }

  setQuotaLimit(device: ConnectedDevice) {
    const input = prompt(
      `Set data limit in MB for "${device.deviceName}" (Enter 0 for Unlimited):`,
      String(device.dataLimitMb || 0)
    );
    if (input !== null && !isNaN(Number(input)) && Number(input) >= 0) {
      this.routerService.setDataLimit(device.id, Number(input)).subscribe(
        (updated) => device.dataLimitMb = updated.dataLimitMb,
        (err) => console.error('Failed to set data limit:', err)
      );
    }
  }

  get filteredDevices(): ConnectedDevice[] {
    return this.dashboardData.devices.filter((d) => {
      const matchesSearch =
        d.deviceName.toLowerCase().includes(this.searchTerm.toLowerCase()) ||
        (d.vendor || '').toLowerCase().includes(this.searchTerm.toLowerCase()) ||
        d.ipAddress.includes(this.searchTerm) ||
        d.macAddress.toLowerCase().includes(this.searchTerm.toLowerCase());

      if (this.filterStatus === 'ONLINE') return matchesSearch && d.online;
      if (this.filterStatus === 'BLOCKED') return matchesSearch && d.blocked;
      if (this.filterStatus === 'TRUSTED') return matchesSearch && d.trusted;
      return matchesSearch;
    });
  }
}