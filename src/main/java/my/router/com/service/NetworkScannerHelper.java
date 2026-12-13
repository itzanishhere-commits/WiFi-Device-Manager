package my.router.com.service;

import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class NetworkScannerHelper {

    private static final Map<String, String> OUI_VENDORS = Map.ofEntries(
            Map.entry("F4:BD:B9", "TIC Fiber / ZTE"),
            Map.entry("AC:BC:32", "Apple"),
            Map.entry("F0:18:98", "Apple"),
            Map.entry("28:6A:BA", "Apple"),
            Map.entry("24:DF:6A", "Samsung"),
            Map.entry("50:01:BB", "Samsung"),
            Map.entry("84:25:DB", "Samsung"),
            Map.entry("64:CC:2E", "Xiaomi / Redmi"),
            Map.entry("78:11:DC", "Xiaomi / Redmi"),
            Map.entry("98:FA:E3", "Xiaomi / Poco"),
            Map.entry("C0:EE:FB", "OnePlus"),
            Map.entry("94:65:2D", "OnePlus"),
            Map.entry("48:2C:A0", "Oppo / Realme"),
            Map.entry("A4:50:46", "Vivo"),
            Map.entry("00:1B:63", "Intel / Laptop"),
            Map.entry("48:51:B7", "Intel / Laptop"),
            Map.entry("34:E6:D7", "Dell"),
            Map.entry("3C:D9:2B", "HP"),
            Map.entry("94:57:A5", "HP"),
            Map.entry("54:EE:75", "Lenovo")
    );

    // Sends a lightweight UDP packet to trigger layer-2 ARP resolution even when a phone screen is locked
    public void sendUdpWakePacket(String ip) {
        try (DatagramSocket socket = new DatagramSocket()) {
            byte[] buf = new byte[]{0};
            DatagramPacket packet = new DatagramPacket(buf, buf.length, InetAddress.getByName(ip), 5353);
            socket.send(packet);
        } catch (Exception ignored) {}
    }

    public void pingSubnetDevices(String subnetPrefix) {
        ExecutorService executor = Executors.newFixedThreadPool(60);
        for (int i = 1; i <= 254; i++) {
            final String ip = subnetPrefix + i;
            executor.submit(() -> {
                sendUdpWakePacket(ip);
                measurePing(ip, 250);
            });
        }
        executor.shutdown();
        try {
            executor.awaitTermination(1200, TimeUnit.MILLISECONDS);
        } catch (InterruptedException ignored) {}
    }

    // Uses real Windows ICMP ping so 10.168.99.1 and 8.8.8.8 respond accurately
    public long measurePing(String ip, int timeoutMs) {
        try {
            Process p = Runtime.getRuntime().exec("ping -n 1 -w " + timeoutMs + " " + ip);
            BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            Pattern timePattern = Pattern.compile("time[=<](\\d+)ms", Pattern.CASE_INSENSITIVE);
            while ((line = reader.readLine()) != null) {
                Matcher m = timePattern.matcher(line);
                if (m.find()) {
                    return Math.max(1, Long.parseLong(m.group(1)));
                }
            }
            return p.waitFor() == 0 ? 1 : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    public String resolveHostName(String ip) {
        try {
            if (ip.endsWith(".1")) return "TIC Fiber Gateway";
            String host = InetAddress.getByName(ip).getHostName();
            return host.equals(ip) ? "Unknown Device" : host;
        } catch (Exception e) {
            return "Unknown Device";
        }
    }

    public String lookupMacVendor(String mac) {
        if (mac == null || mac.length() < 8) return "Unknown Vendor";
        String prefix = mac.substring(0, 8).toUpperCase();
        if (OUI_VENDORS.containsKey(prefix)) return OUI_VENDORS.get(prefix);

        char second = mac.charAt(1);
        if (second == '2' || second == '6' || second == 'A' || second == 'E') {
            return "Randomized Mobile MAC";
        }
        return "Standard NIC";
    }

    public String detectDeviceType(String ip, String mac, String hostName) {
        if (ip.endsWith(".1")) return "ROUTER";
        String lower = hostName.toLowerCase();

        if (lower.contains("desktop") || lower.contains("laptop") || lower.contains("macbook")
                || lower.contains("pc") || lower.contains("hp") || lower.contains("dell")
                || lower.contains("lenovo") || lower.contains("sparkz")) {
            return "LAPTOP";
        }
        if (lower.contains("iphone") || lower.contains("android") || lower.contains("galaxy")
                || lower.contains("redmi") || lower.contains("oneplus") || lower.contains("vivo")
                || lower.contains("oppo") || lower.contains("realme")) {
            return "MOBILE";
        }
        if (mac.length() >= 2) {
            char second = mac.charAt(1);
            if (second == '2' || second == '6' || second == 'A' || second == 'E') return "MOBILE";
        }
        return "LAPTOP";
    }

    public String formatDefaultName(String type, String vendor, String ip) {
        String lastOctet = ip.substring(ip.lastIndexOf('.') + 1);
        if (!vendor.equals("Standard NIC") && !vendor.equals("Randomized Mobile MAC")) {
            return vendor + " (#" + lastOctet + ")";
        }
        return switch (type) {
            case "MOBILE" -> "Mobile Device (#" + lastOctet + ")";
            case "LAPTOP" -> "Laptop / PC (#" + lastOctet + ")";
            default -> "Connected Device (#" + lastOctet + ")";
        };
    }

    public String formatDuration(LocalDateTime start, LocalDateTime end) {
        if (start == null) return "0s";
        Duration diff = Duration.between(start, end);
        long h = diff.toHours();
        long m = diff.toMinutes() % 60;
        long s = diff.getSeconds() % 60;
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + s + "s";
        return s + "s";
    }
}
