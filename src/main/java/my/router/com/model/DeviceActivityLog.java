package my.router.com.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "device_activity_logs")
public class DeviceActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String macAddress;
    private String ipAddress;
    private String applicationName; // e.g., YouTube, Instagram, Netflix
    private String domain;          // e.g., googlevideo.com
    private Long bytesUsed;         // Data used in bytes
    private LocalDateTime timestamp;

    public DeviceActivityLog() {}

    public DeviceActivityLog(String macAddress, String ipAddress, String applicationName, String domain, Long bytesUsed) {
        this.macAddress = macAddress;
        this.ipAddress = ipAddress;
        this.applicationName = applicationName;
        this.domain = domain;
        this.bytesUsed = bytesUsed;
        this.timestamp = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public String getMacAddress() { return macAddress; }
    public void setMacAddress(String macAddress) { this.macAddress = macAddress; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getApplicationName() { return applicationName; }
    public void setApplicationName(String applicationName) { this.applicationName = applicationName; }
    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }
    public Long getBytesUsed() { return bytesUsed; }
    public void setBytesUsed(Long bytesUsed) { this.bytesUsed = bytesUsed; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
