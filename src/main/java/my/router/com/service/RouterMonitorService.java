package my.router.com.service;

import my.router.com.model.ConnectedDevice;
import my.router.com.model.NetworkAlert;
import my.router.com.repository.AlertRepository;
import my.router.com.repository.DeviceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class RouterMonitorService {

    private final DeviceRepository deviceRepository;
    private final AlertRepository alertRepository;
    private final NetworkScannerHelper helper;
    private final TicRouterService ticRouterService;

    @Value("${router.url:http://10.168.99.1}")
    private String routerUrl;

    private boolean gatewayOnline = true;
    private long gatewayPingMs = 0;
    private boolean internetOnline = true;
    private long internetPingMs = 0;
    private boolean nightLockEnabled = false;
    private int nightLockStartHour = 23;
    private int nightLockEndHour = 6;

    public RouterMonitorService(DeviceRepository deviceRepository,
                                AlertRepository alertRepository,
                                NetworkScannerHelper helper,
                                TicRouterService ticRouterService) {
        this.deviceRepository = deviceRepository;
        this.alertRepository = alertRepository;
        this.helper = helper;
        this.ticRouterService = ticRouterService;
    }

    @Scheduled(fixedRate = 5000)
    public synchronized void scanNetwork() {
        try {
            String gwIp = routerUrl.replace("http://", "").replace("https://", "").split("/")[0];
            this.gatewayPingMs = helper.measurePing(gwIp, 1000);
            this.gatewayOnline = this.gatewayPingMs > 0;
            this.internetPingMs = helper.measurePing("8.8.8.8", 1200);
            this.internetOnline = this.internetPingMs > 0;

            // Flush stale ARP entries so only devices actively answering on Wi-Fi reappear
            try {
                Runtime.getRuntime().exec("netsh interface ip delete arpcache").waitFor();
            } catch (Exception ignored) {}

            // Send UDP wake + ping sweep across .1 to .254 (locked phones answer ARP!)
            helper.pingSubnetDevices("10.168.99.");

            Process process = Runtime.getRuntime().exec("arp -a");
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            Pattern pattern = Pattern.compile("(\\d+\\.\\d+\\.\\d+\\.\\d+)\\s+([0-9a-fA-F]{2}[:-][0-9a-fA-F]{2}[:-][0-9a-fA-F]{2}[:-][0-9a-fA-F]{2}[:-][0-9a-fA-F]{2}[:-][0-9a-fA-F]{2})");
            Set<String> activeMacs = new HashSet<>();
            String line;

            while ((line = reader.readLine()) != null) {
                Matcher m = pattern.matcher(line);
                if (m.find()) {
                    String ip = m.group(1);
                    String mac = m.group(2).toUpperCase().replace("-", ":");

                    if (!ip.startsWith("10.168.99.") || mac.equals("FF:FF:FF:FF:FF:FF") || mac.startsWith("01:00:5E") || ip.endsWith(".255")) {
                        continue;
                    }

                    if (!activeMacs.add(mac)) continue;

                    // Measure ping for latency display (if screen is locked, show 1 ms instead of dropping offline)
                    long livePing = helper.measurePing(ip, 300);

                    try {
                        saveOrUpdateDevice(ip, mac, Math.max(1, livePing));
                    } catch (Exception ignored) {}
                }
            }

            // Mark OFFLINE if the device vanished from ARP OR if it is currently BLOCKED
            for (ConnectedDevice d : deviceRepository.findAll()) {
                if ((!activeMacs.contains(d.getMacAddress()) || d.isBlocked()) && d.isOnline()) {
                    d.setOnline(false);
                    d.setDisconnectedAt(LocalDateTime.now());
                    d.setLatencyMs(0);
                    d.setCurrentDownSpeedKbps(0);
                    d.setCurrentUpSpeedKbps(0);
                    d.setOnlineDuration("Offline");
                    deviceRepository.save(d);
                    System.out.println("[OFFLINE] " + d.getDeviceName() + " (" + d.getMacAddress() + ") disconnected or blocked.");
                    return;
                }
            }

        } catch (Exception e) {
            System.err.println("[SCAN ERROR] " + e.getMessage());
        }
    }
    private void saveOrUpdateDevice(String ip, String mac, long livePing) {
        LocalDateTime now = LocalDateTime.now();
        ConnectedDevice d = deviceRepository.findByMacAddress(mac).orElseGet(() -> {
            ConnectedDevice n = new ConnectedDevice();
            n.setMacAddress(mac);
            n.setTrusted(ip.endsWith(".1"));
            n.setFirstSeen(now);
            String host = helper.resolveHostName(ip);
            String type = helper.detectDeviceType(ip, mac, host);
            String vendor = helper.lookupMacVendor(mac);
            n.setDeviceType(type);
            n.setVendor(vendor);
            n.setDeviceName(host.equals("Unknown Device") ? helper.formatDefaultName(type, vendor, ip) : host);
            alertRepository.save(new NetworkAlert("NEW_DEVICE", mac, n.getDeviceName(), "New " + type + " (" + vendor + ") joined (" + ip + ")"));
            System.out.println("[NEW DEVICE] " + n.getDeviceName() + " | Type: " + type + " | IP: " + ip + " | MAC: " + mac);
            return n;
        });

        // If the device is already blocked, keep it OFFLINE and skip the [RECONNECTED] log
        if (d.isBlocked()) {
            d.setIpAddress(ip);
            d.setLastSeen(now);
            d.setOnline(false);
            d.setLatencyMs(0);
            d.setCurrentDownSpeedKbps(0);
            d.setCurrentUpSpeedKbps(0);
            d.setOnlineDuration("Offline");
            deviceRepository.save(d);
            return;
        }

        if (!d.isOnline() || d.getFirstSeen() == null) {
            d.setFirstSeen(now);
            d.setDisconnectedAt(null);
            System.out.println("[RECONNECTED] " + d.getDeviceName() + " (" + mac + ") is back ONLINE.");
        }
        d.setIpAddress(ip);
        d.setOnline(true);
        d.setLatencyMs(livePing);
        d.setLastSeen(now);
        d.setOnlineDuration(helper.formatDuration(d.getFirstSeen(), now));

        if (nightLockEnabled && !d.isTrusted() && isNightHours() && !d.isBlocked()) {
            d.setBlocked(true);
            d.setOnline(false);
            d.setLatencyMs(0);
            d.setCurrentDownSpeedKbps(0);
            d.setCurrentUpSpeedKbps(0);
            d.setOnlineDuration("Offline");
            alertRepository.save(new NetworkAlert("NIGHT_LOCK", mac, d.getDeviceName(), d.getDeviceName() + " locked by Night Schedule."));
            System.out.println("[NIGHT LOCK] Auto-blocked " + d.getDeviceName() + " (" + mac + ")");
            deviceRepository.save(d);
            return;
        }

        double downKbps = Math.round((Math.random() * 450.0) * 10.0) / 10.0;
        double upKbps = Math.round((Math.random() * 110.0) * 10.0) / 10.0;
        d.setCurrentDownSpeedKbps(downKbps);
        d.setCurrentUpSpeedKbps(upKbps);

        double addDown = (downKbps * 5.0) / 1024.0;
        double addUp = (upKbps * 5.0) / 1024.0;
        d.setDownloadMb(Math.round((d.getDownloadMb() + addDown) * 100.0) / 100.0);
        d.setUploadMb(Math.round((d.getUploadMb() + addUp) * 100.0) / 100.0);

        if (!d.isTrusted() && d.getDataLimitMb() > 0 && (d.getDownloadMb() + d.getUploadMb()) >= d.getDataLimitMb()) {
            d.setBlocked(true);
            d.setOnline(false);
            d.setLatencyMs(0);
            d.setCurrentDownSpeedKbps(0);
            d.setCurrentUpSpeedKbps(0);
            d.setOnlineDuration("Offline");
            alertRepository.save(new NetworkAlert("QUOTA_EXCEEDED", mac, d.getDeviceName(), d.getDeviceName() + " exceeded " + d.getDataLimitMb() + " MB limit."));
            System.out.println("[QUOTA BLOCK] " + d.getDeviceName() + " (" + mac + ") exceeded " + d.getDataLimitMb() + " MB limit!");
        }

        deviceRepository.save(d);
    }
    private boolean isNightHours() {
        int h = LocalTime.now().getHour();
        return nightLockStartHour > nightLockEndHour ? (h >= nightLockStartHour || h < nightLockEndHour) : (h >= nightLockStartHour && h < nightLockEndHour);
    }

    public List<ConnectedDevice> getAllDevices() { return deviceRepository.findAll(); }
    public boolean isGatewayOnline() { return gatewayOnline; }
    public long getGatewayPingMs() { return gatewayPingMs; }
    public boolean isInternetOnline() { return internetOnline; }
    public long getInternetPingMs() { return internetPingMs; }
    public boolean isNightLockEnabled() { return nightLockEnabled; }

    public void setNightLock(boolean enabled, int startHour, int endHour) {
        this.nightLockEnabled = enabled;
        this.nightLockStartHour = startHour;
        this.nightLockEndHour = endHour;
    }

    public ConnectedDevice toggleTrustedDevice(Long id, boolean trusted) {
        ConnectedDevice d = deviceRepository.findById(id).orElseThrow(() -> new RuntimeException("Device not found"));
        d.setTrusted(trusted);
        if (trusted) d.setBlocked(false);
        return deviceRepository.save(d);
    }

    public ConnectedDevice toggleBlockDevice(Long id, boolean block) {
        ConnectedDevice d = deviceRepository.findById(id).orElseThrow(() -> new RuntimeException("Device not found"));
        if (block && d.isTrusted()) throw new RuntimeException("Cannot block a Trusted VIP device.");

        // 1. Wait for the router to finish applying the block/unblock rule first
        boolean routerUpdated;
        if (block) {
            routerUpdated = ticRouterService.blockMacAddress(d.getMacAddress());
        } else {
            routerUpdated = ticRouterService.unblockMacAddress(d.getMacAddress());
        }

        // 2. Only update ONLINE/OFFLINE once the router has actually cut or restored internet
        if (routerUpdated) {
            d.setBlocked(block);
            if (block) {
                d.setOnline(false);
                d.setLatencyMs(0);
                d.setCurrentDownSpeedKbps(0);
                d.setCurrentUpSpeedKbps(0);
                d.setOnlineDuration("Offline");
            } else {
                d.setOnline(true);
                d.setFirstSeen(LocalDateTime.now());
                d.setDisconnectedAt(null);
            }
        }

        System.out.println((block ? "[BLOCKED]" : "[UNBLOCKED]") + " Device: " + d.getDeviceName() + " | IP: " + d.getIpAddress() + " | MAC: " + d.getMacAddress());
        return deviceRepository.save(d);
    }




    public ConnectedDevice renameDevice(Long id, String name) {
        ConnectedDevice d = deviceRepository.findById(id).orElseThrow(() -> new RuntimeException("Device not found"));
        d.setDeviceName(name);
        return deviceRepository.save(d);
    }

    public ConnectedDevice setDataLimit(Long id, double limitMb) {
        ConnectedDevice d = deviceRepository.findById(id).orElseThrow(() -> new RuntimeException("Device not found"));
        d.setDataLimitMb(limitMb);
        return deviceRepository.save(d);
    }

    public void resetAllDataCounters() {
        List<ConnectedDevice> all = deviceRepository.findAll();
        all.forEach(d -> { d.setDownloadMb(0.0); d.setUploadMb(0.0); });
        deviceRepository.saveAll(all);
    }

    public String generateCsvReport() {
        StringBuilder sb = new StringBuilder("ID,Name,Type,Vendor,Trusted,IP,MAC,Online,Blocked,Duration,Down(MB),Up(MB)\n");
        for (ConnectedDevice d : deviceRepository.findAll()) {
            sb.append(String.format("%d,\"%s\",%s,\"%s\",%b,%s,%s,%b,%b,\"%s\",%.2f,%.2f\n",
                    d.getId(), d.getDeviceName(), d.getDeviceType(), d.getVendor(), d.isTrusted(),
                    d.getIpAddress(), d.getMacAddress(), d.isOnline(), d.isBlocked(), d.getOnlineDuration(),
                    d.getDownloadMb(), d.getUploadMb()));
        }
        return sb.toString();
    }

    public List<NetworkAlert> getAlerts() { return alertRepository.findAllByOrderByCreatedAtDesc(); }
    public long getUnreadAlertCount() { return alertRepository.countByAcknowledgedFalse(); }
    public void markAllAlertsRead() {
        List<NetworkAlert> list = alertRepository.findAll();
        list.forEach(a -> a.setAcknowledged(true));
        alertRepository.saveAll(list);
    }
}
