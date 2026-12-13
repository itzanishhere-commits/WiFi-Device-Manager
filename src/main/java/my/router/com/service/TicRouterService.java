package my.router.com.service;

import org.springframework.stereotype.Service;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class TicRouterService {

    private static final String ROUTER_IP = "http://10.168.99.1";
    private static final String ROUTER_USER = "admin";
    private static final String ROUTER_PASS = "admin";

    private final HttpClient httpClient;

    public TicRouterService() {
        // Automatically preserves router session cookies across requests
        this.httpClient = HttpClient.newBuilder()
                .cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Fetches a router page; automatically logs in ONLY if the session has expired.
     */
    private String fetchAuthenticatedPage(String path) throws Exception {
        String html = fetchPage(path);
        if (html.contains("login.asp") || html.contains("formLogin") || !html.contains("csrftoken")) {
            login();
            html = fetchPage(path);
        }
        return html;
    }


    /**
     * Fast Block: 1 GET + 1 POST (reuses active session, no redundant firewall reloads)
     */
    public synchronized boolean blockMacAddress(String macAddress) {
        try {
            String formattedMac = macAddress.replace("-", ":").toUpperCase();

            // 1. Open Add MAC page (auto-logs in if session expired)
            String addHtml = fetchAuthenticatedPage("/secu_macfilter_src_add.asp");
            String csrfToken1 = extractCsrfToken(addHtml);

            // 2. Add MAC to BlackList
            Map<String, String> addMacPayload = new LinkedHashMap<>();
            addMacPayload.put("mac", formattedMac);
            addMacPayload.put("action", "ad");
            addMacPayload.put("submit-url", "/secu_macfilter_src.asp");
            addMacPayload.put("csrftoken", csrfToken1);
            postForm("/boaform/admin/formRteMacFilter", addMacPayload, "/secu_macfilter_src_add.asp");

            // 3. Apply Changes so the router immediately enforces the firewall block
            String updatedHtml = fetchAuthenticatedPage("/secu_macfilter_src.asp");
            String csrfToken2 = extractCsrfToken(updatedHtml);

            Map<String, String> applyPayload = new LinkedHashMap<>();
            applyPayload.put("macFilterEnble", "on");
            applyPayload.put("macFilterMode", "off");
            applyPayload.put("action", "mode");
            applyPayload.put("bcdata", "le");
            applyPayload.put("submit-url", ROUTER_IP + "/secu_macfilter_src.asp");
            applyPayload.put("csrftoken", csrfToken2);
            postForm("/boaform/admin/formRteMacFilter", applyPayload, "/secu_macfilter_src.asp");

            System.out.println("✅ Blocked MAC on TIC Fiber Router: " + formattedMac);
            return true;

        } catch (Exception e) {
            System.err.println("❌ Failed to block MAC on router: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public synchronized boolean unblockMacAddress(String macAddress) {
        try {
            String dashMac = macAddress.replace(":", "-").toUpperCase();

            // 1. Fetch MAC Filter table (auto-logs in if session expired)
            String html = fetchAuthenticatedPage("/secu_macfilter_src.asp");
            String csrfToken1 = extractCsrfToken(html);

            // 2. Extract exact row name & instnum from push(new it_nr(...))
            Pattern rulePattern = Pattern.compile(
                    "it_nr\\(\"([^\"]+)\".*?\"mac\",\\s*\"" + Pattern.quote(dashMac) + "\".*?\"instnum\",\\s*(\\d+)",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL
            );
            Matcher matcher = rulePattern.matcher(html);

            if (!matcher.find()) {
                System.out.println("ℹ️ MAC not found in router rules (already unblocked): " + dashMac);
                return true;
            }

            String rowName = matcher.group(1);
            String instNum = matcher.group(2);

            String bcdata = "ld4:name" + rowName.length() + ":" + rowName
                    + "7:devname0:"
                    + "3:mac" + dashMac.length() + ":" + dashMac
                    + "6:enablei1e"
                    + "4:modei0e"
                    + "7:instnumi" + instNum + "eee";

            // 3. Delete MAC entry
            Map<String, String> deletePayload = new LinkedHashMap<>();
            deletePayload.put("macFilterEnble", "on");
            deletePayload.put("macFilterMode", "off");
            deletePayload.put("action", "rm");
            deletePayload.put("bcdata", bcdata);
            deletePayload.put("submit-url", ROUTER_IP + "/secu_macfilter_src.asp");
            deletePayload.put("csrftoken", csrfToken1);
            postForm("/boaform/admin/formRteMacFilter", deletePayload, "/secu_macfilter_src.asp");

            // 4. Apply Changes so the router immediately flushes the deleted rule
            String refreshedHtml = fetchAuthenticatedPage("/secu_macfilter_src.asp");
            String csrfToken2 = extractCsrfToken(refreshedHtml);

            Map<String, String> applyPayload = new LinkedHashMap<>();
            applyPayload.put("macFilterEnble", "on");
            applyPayload.put("macFilterMode", "off");
            applyPayload.put("action", "mode");
            applyPayload.put("bcdata", "le");
            applyPayload.put("submit-url", ROUTER_IP + "/secu_macfilter_src.asp");
            applyPayload.put("csrftoken", csrfToken2);
            postForm("/boaform/admin/formRteMacFilter", applyPayload, "/secu_macfilter_src.asp");

            System.out.println("✅ Unblocked MAC on TIC Fiber Router: " + dashMac);
            return true;

        } catch (Exception e) {
            System.err.println("❌ Failed to unblock MAC on router: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    private void login() throws Exception {
        // Visit login page first to initialize session cookie
        fetchPage("/admin/login.asp");

        Map<String, String> loginData = new LinkedHashMap<>();
        loginData.put("username1", ROUTER_USER);
        loginData.put("psd1", ROUTER_PASS);
        loginData.put("username", ROUTER_USER);
        loginData.put("psd", ROUTER_PASS);
        loginData.put("sec_lang", "0");
        loginData.put("loginSelinit", "");
        loginData.put("ismobile", "");

        postForm("/boaform/admin/formLogin", loginData, "/admin/login.asp");
    }

    private String fetchPage(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ROUTER_IP + path))
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    private String postForm(String path, Map<String, String> formData, String refererPath) throws Exception {
        String encodedBody = formData.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "="
                        + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ROUTER_IP + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Origin", ROUTER_IP)
                .header("Referer", ROUTER_IP + refererPath)
                .POST(HttpRequest.BodyPublishers.ofString(encodedBody))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        System.out.println("POST " + path + " -> Status: " + response.statusCode());
        return response.body();
    }

    private String extractCsrfToken(String html) {
        // Matches: name="csrftoken" value="..." or name='csrftoken' value='...'
        Matcher m = Pattern.compile("name=[\"']?csrftoken[\"']?[^>]*value=[\"']?([a-fA-F0-9]+)[\"']?",
                Pattern.CASE_INSENSITIVE).matcher(html);
        if (m.find()) {
            return m.group(1);
        }
        // Fallback if value attribute appears before name attribute
        Matcher mReverse = Pattern.compile("value=[\"']?([a-fA-F0-9]{16,})[\"']?[^>]*name=[\"']?csrftoken[\"']?",
                Pattern.CASE_INSENSITIVE).matcher(html);
        if (mReverse.find()) {
            return mReverse.group(1);
        }
        throw new RuntimeException("CSRF token not found in HTML response");
    }
}
