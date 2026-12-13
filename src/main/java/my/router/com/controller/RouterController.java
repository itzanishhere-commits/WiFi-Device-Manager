package my.router.com.controller;

import my.router.com.model.ConnectedDevice;
import my.router.com.model.DeviceActivityLog;
import my.router.com.model.NetworkAlert;
import my.router.com.service.RouterMonitorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/router")
public class RouterController {

    private final RouterMonitorService routerService;

    public RouterController(RouterMonitorService routerService) {
        this.routerService = routerService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboardData() {
        List<ConnectedDevice> devices = routerService.getAllDevices();

        long onlineCount = devices.stream().filter(ConnectedDevice::isOnline).count();
        long blockedCount = devices.stream().filter(ConnectedDevice::isBlocked).count();
        double totalDownload = devices.stream().mapToDouble(ConnectedDevice::getDownloadMb).sum();
        double totalUpload = devices.stream().mapToDouble(ConnectedDevice::getUploadMb).sum();
        double liveDownKbps = devices.stream().mapToDouble(ConnectedDevice::getCurrentDownSpeedKbps).sum();
        double liveUpKbps = devices.stream().mapToDouble(ConnectedDevice::getCurrentUpSpeedKbps).sum();

        Map<String, Object> response = new HashMap<>();
        response.put("gatewayOnline", routerService.isGatewayOnline());
        response.put("gatewayPingMs", routerService.getGatewayPingMs());
        response.put("internetOnline", routerService.isInternetOnline());
        response.put("internetPingMs", routerService.getInternetPingMs());
        response.put("nightLockEnabled", routerService.isNightLockEnabled());
        response.put("totalDevices", devices.size());
        response.put("onlineDevices", onlineCount);
        response.put("blockedDevices", blockedCount);
        response.put("totalDownloadMb", Math.round(totalDownload * 100.0) / 100.0);
        response.put("totalUploadMb", Math.round(totalUpload * 100.0) / 100.0);
        response.put("liveDownSpeedKbps", Math.round(liveDownKbps * 10.0) / 10.0);
        response.put("liveUpSpeedKbps", Math.round(liveUpKbps * 10.0) / 10.0);
        response.put("unreadAlerts", routerService.getUnreadAlertCount());
        response.put("devices", devices);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/scan")
    public ResponseEntity<Map<String, String>> triggerScan() {
        routerService.scanNetwork();
        Map<String, String> res = new HashMap<>();
        res.put("status", "Scan completed");
        return ResponseEntity.ok(res);
    }

    @PostMapping("/devices/{id}/block")
    public ResponseEntity<ConnectedDevice> blockDevice(@PathVariable Long id) {
        return ResponseEntity.ok(routerService.toggleBlockDevice(id, true));
    }

    @PostMapping("/devices/{id}/unblock")
    public ResponseEntity<ConnectedDevice> unblockDevice(@PathVariable Long id) {
        return ResponseEntity.ok(routerService.toggleBlockDevice(id, false));
    }

    @PostMapping("/devices/{id}/trust")
    public ResponseEntity<ConnectedDevice> setTrusted(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        return ResponseEntity.ok(routerService.toggleTrustedDevice(id, body.getOrDefault("trusted", true)));
    }

    @PutMapping("/devices/{id}/rename")
    public ResponseEntity<ConnectedDevice> renameDevice(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(routerService.renameDevice(id, body.get("name")));
    }

    @PostMapping("/night-lock")
    public ResponseEntity<Map<String, Object>> configureNightLock(@RequestBody Map<String, Object> body) {
        boolean enabled = (boolean) body.getOrDefault("enabled", false);
        int startHour = (int) body.getOrDefault("startHour", 23);
        int endHour = (int) body.getOrDefault("endHour", 6);
        routerService.setNightLock(enabled, startHour, endHour);

        Map<String, Object> res = new HashMap<>();
        res.put("nightLockEnabled", enabled);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/reset-stats")
    public ResponseEntity<Map<String, String>> resetStats() {
        routerService.resetAllDataCounters();
        Map<String, String> res = new HashMap<>();
        res.put("status", "Counters reset");
        return ResponseEntity.ok(res);
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<NetworkAlert>> getAlerts() {
        return ResponseEntity.ok(routerService.getAlerts());
    }

    @PostMapping("/alerts/read")
    public ResponseEntity<Map<String, String>> markAlertsRead() {
        routerService.markAllAlertsRead();
        Map<String, String> res = new HashMap<>();
        res.put("status", "Alerts marked read");
        return ResponseEntity.ok(res);
    }
}
