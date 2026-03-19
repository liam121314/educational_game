import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ServerConnectionTest {
    public static void main(String[] args) {
        System.out.println("=== Java HTTP Connection Test ===");
        
        HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
        
        // Test 1: Health endpoint
        System.out.println("\n1. Testing health endpoint...");
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:3000/api/health"))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
            
            HttpResponse<String> response = client.send(request, 
                HttpResponse.BodyHandlers.ofString());
            
            System.out.println("✓ Health check successful!");
            System.out.println("Status Code: " + response.statusCode());
            System.out.println("Response: " + response.body());
            
        } catch (Exception e) {
            System.err.println("✗ Health check failed:");
            System.err.println("Error: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
        }
        
        // Test 2: Login endpoint (should fail with 400 but connection should work)
        System.out.println("\n2. Testing login endpoint (empty request)...");
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:3000/api/login"))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                .build();
            
            HttpResponse<String> response = client.send(request, 
                HttpResponse.BodyHandlers.ofString());
            
            System.out.println("✓ Login endpoint reachable!");
            System.out.println("Status Code: " + response.statusCode());
            System.out.println("Response: " + response.body());
            
        } catch (Exception e) {
            System.err.println("✗ Login endpoint test failed:");
            System.err.println("Error: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
        }
        
        // Test 3: Test actual login request
        System.out.println("\n3. Testing actual login request...");
        try {
            String loginJson = "{\"username\":\"testuser\",\"password\":\"testpass\"}";
            
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:3000/api/login"))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(loginJson))
                .build();
            
            HttpResponse<String> response = client.send(request, 
                HttpResponse.BodyHandlers.ofString());
            
            System.out.println("✓ Login request completed!");
            System.out.println("Status Code: " + response.statusCode());
            System.out.println("Response: " + response.body());
            
        } catch (Exception e) {
            System.err.println("✗ Login request failed:");
            System.err.println("Error: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("\n=== Test Complete ===");
        System.out.println("\nIf all tests failed with connection errors, the server is not running.");
        System.out.println("If health check works but login fails, there's an application issue.");
    }
}