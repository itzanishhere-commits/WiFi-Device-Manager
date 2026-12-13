package my.router.com.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "network_alerts")
public class NetworkAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String alertType; // "NEW_DEVICE", "QUOTA_EXCEEDED", "DEVICE_BLOCKED"
    private String macAddress;
    private String deviceName;
    private String message;
    private boolean acknowledged;
    private LocalDateTime createdAt;

    public NetworkAlert() {}

    public NetworkAlert(String alertType, String macAddress, String deviceName, String message) {
        this.alertType = alertType;
        this.macAddress = macAddress;
        this.deviceName = deviceName;
        this.message = message;
        this.acknowledged = false;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getAlertType() { return alertType; }
    public String getMacAddress() { return macAddress; }
    public String getDeviceName() { return deviceName; }
    public String getMessage() { return message; }
    public boolean isAcknowledged() { return acknowledged; }
    public void setAcknowledged(boolean acknowledged) { this.acknowledged = acknowledged; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
