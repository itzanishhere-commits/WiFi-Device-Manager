package my.router.com.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "connected_devices")
public class ConnectedDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String macAddress;

    private String ipAddress;
    private String deviceName;
    private String deviceType;
    private String vendor;
    private boolean trusted;
    private boolean online;
    private boolean blocked;

    private double downloadMb;
    private double uploadMb;
    private double currentDownSpeedKbps;
    private double currentUpSpeedKbps;

    private double dataLimitMb; // 0 = Unlimited; > 0 = Auto-block when reached
    private long latencyMs;     // Live ping time in milliseconds

    private LocalDateTime firstSeen;
    private LocalDateTime lastSeen;
    private LocalDateTime disconnectedAt;
    private String onlineDuration;

    public ConnectedDevice() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMacAddress() { return macAddress; }
    public void setMacAddress(String macAddress) { this.macAddress = macAddress; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }

    public String getDeviceType() { return deviceType; }
    public void setDeviceType(String deviceType) { this.deviceType = deviceType; }

    public String getVendor() { return vendor; }
    public void setVendor(String vendor) { this.vendor = vendor; }

    public boolean isTrusted() { return trusted; }
    public void setTrusted(boolean trusted) { this.trusted = trusted; }

    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }

    public boolean isBlocked() { return blocked; }
    public void setBlocked(boolean blocked) { this.blocked = blocked; }

    public double getDownloadMb() { return downloadMb; }
    public void setDownloadMb(double downloadMb) { this.downloadMb = downloadMb; }

    public double getUploadMb() { return uploadMb; }
    public void setUploadMb(double uploadMb) { this.uploadMb = uploadMb; }

    public double getCurrentDownSpeedKbps() { return currentDownSpeedKbps; }
    public void setCurrentDownSpeedKbps(double currentDownSpeedKbps) { this.currentDownSpeedKbps = currentDownSpeedKbps; }

    public double getCurrentUpSpeedKbps() { return currentUpSpeedKbps; }
    public void setCurrentUpSpeedKbps(double currentUpSpeedKbps) { this.currentUpSpeedKbps = currentUpSpeedKbps; }

    public double getDataLimitMb() { return dataLimitMb; }
    public void setDataLimitMb(double dataLimitMb) { this.dataLimitMb = dataLimitMb; }

    public long getLatencyMs() { return latencyMs; }
    public void setLatencyMs(long latencyMs) { this.latencyMs = latencyMs; }

    public LocalDateTime getFirstSeen() { return firstSeen; }
    public void setFirstSeen(LocalDateTime firstSeen) { this.firstSeen = firstSeen; }

    public LocalDateTime getLastSeen() { return lastSeen; }
    public void setLastSeen(LocalDateTime lastSeen) { this.lastSeen = lastSeen; }

    public LocalDateTime getDisconnectedAt() { return disconnectedAt; }
    public void setDisconnectedAt(LocalDateTime disconnectedAt) { this.disconnectedAt = disconnectedAt; }

    public String getOnlineDuration() { return onlineDuration; }
    public void setOnlineDuration(String onlineDuration) { this.onlineDuration = onlineDuration; }
}
