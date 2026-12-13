package my.router.com.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/test")
public class TestController {

    // GET endpoint to check connection
    @GetMapping("/ping")
    public ResponseEntity<Map<String, Object>> ping() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "CONNECTED");
        response.put("message", "Spring Boot Backend is successfully talking to Angular 8!");
        response.put("serverTime", LocalDateTime.now().toString());
        return ResponseEntity.ok(response);
    }

    // POST endpoint to test sending data from Angular
    @PostMapping("/echo")
    public ResponseEntity<Map<String, Object>> echo(@RequestBody Map<String, String> data) {
        String userMessage = data.getOrDefault("message", "Empty");
        System.out.println("Received from Angular: " + userMessage);

        Map<String, Object> response = new HashMap<>();
        response.put("reply", "Backend received: " + userMessage);
        return ResponseEntity.ok(response);
    }
}
