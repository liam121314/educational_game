// APIClient.java - Using URLConnection instead of HttpClient to avoid parsing issues
import java.net.URL;
import java.net.HttpURLConnection;
import java.io.*;
import java.nio.charset.StandardCharsets;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

public class APIClient {
    private static final String BASE_URL = "http://localhost:3000/api";
    private final Gson gson;
    private String authToken;
    
    public APIClient() {
        this.gson = new Gson();
        this.authToken = null;
    }
    
    // Helper method to make HTTP requests using URLConnection
    private String makeHttpRequest(String urlString, String method, String jsonBody, boolean useAuth) throws Exception {
        System.out.println("DEBUG: Making " + method + " request to: " + urlString);
        if (jsonBody != null) {
            System.out.println("DEBUG: Request body: " + jsonBody);
        }
        
        URL url = new URL(urlString);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        
        try {
            // Set request method
            connection.setRequestMethod(method);
            
            // Set headers
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "JavaEducationalGameClient/1.0");
            connection.setRequestProperty("Connection", "close");
            
            if (useAuth && authToken != null) {
                connection.setRequestProperty("Authorization", "Bearer " + authToken);
            }
            
            // Set timeouts
            connection.setConnectTimeout(10000); // 10 seconds
            connection.setReadTimeout(30000);    // 30 seconds
            
            // If we have a body, send it
            if (jsonBody != null) {
                connection.setDoOutput(true);
                try (OutputStream os = connection.getOutputStream()) {
                    byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }
            }
            
            // Get response
            int responseCode = connection.getResponseCode();
            System.out.println("DEBUG: Response code: " + responseCode);
            
            // Read response body
            InputStream inputStream;
            if (responseCode >= 200 && responseCode < 300) {
                inputStream = connection.getInputStream();
            } else {
                inputStream = connection.getErrorStream();
            }
            
            StringBuilder response = new StringBuilder();
            if (inputStream != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }
            }
            
            String responseBody = response.toString();
            System.out.println("DEBUG: Response body: " + responseBody);
            
            if (responseCode >= 200 && responseCode < 300) {
                return responseBody;
            } else {
                throw new Exception("HTTP " + responseCode + ": " + responseBody);
            }
            
        } finally {
            connection.disconnect();
        }
    }
    
    // Register new user
    public UserResponse register(String username, String email, String password) throws Exception {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("username", username);
        requestBody.addProperty("email", email);
        requestBody.addProperty("password", password);
        
        try {
            String responseBody = makeHttpRequest(
                BASE_URL + "/register", 
                "POST", 
                gson.toJson(requestBody), 
                false
            );
            
            UserResponse userResponse = gson.fromJson(responseBody, UserResponse.class);
            this.authToken = userResponse.token;
            return userResponse;
            
        } catch (Exception e) {
            if (e.getMessage().contains("Connection refused")) {
                throw new Exception("Cannot connect to server. Make sure the server is running on port 3000.");
            } else if (e.getMessage().contains("HTTP 400")) {
                try {
                    ErrorResponse error = gson.fromJson(e.getMessage().substring(e.getMessage().indexOf("{")), ErrorResponse.class);
                    throw new Exception("Registration failed: " + error.error);
                } catch (Exception parseError) {
                    throw new Exception("Registration failed: " + e.getMessage());
                }
            } else {
                throw new Exception("Registration failed: " + e.getMessage());
            }
        }
    }
    
    // Login user
    public UserResponse login(String username, String password) throws Exception {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("username", username);
        requestBody.addProperty("password", password);
        
        try {
            String responseBody = makeHttpRequest(
                BASE_URL + "/login", 
                "POST", 
                gson.toJson(requestBody), 
                false
            );
            
            UserResponse userResponse = gson.fromJson(responseBody, UserResponse.class);
            this.authToken = userResponse.token;
            return userResponse;
            
        } catch (Exception e) {
            if (e.getMessage().contains("Connection refused")) {
                throw new Exception("Cannot connect to server. Make sure the server is running on port 3000.");
            } else if (e.getMessage().contains("HTTP 401")) {
                try {
                    String errorPart = e.getMessage().substring(e.getMessage().indexOf("{"));
                    ErrorResponse error = gson.fromJson(errorPart, ErrorResponse.class);
                    throw new Exception("Login failed: " + error.error);
                } catch (Exception parseError) {
                    throw new Exception("Login failed: Invalid credentials");
                }
            } else {
                throw new Exception("Login failed: " + e.getMessage());
            }
        }
    }
    
    // Get user profile
    public User getProfile() throws Exception {
        if (authToken == null) {
            throw new Exception("Not authenticated. Please login first.");
        }
        
        try {
            String responseBody = makeHttpRequest(
                BASE_URL + "/profile", 
                "GET", 
                null, 
                true
            );
            
            ProfileResponse profileResponse = gson.fromJson(responseBody, ProfileResponse.class);
            return profileResponse.user;
            
        } catch (Exception e) {
            throw new Exception("Failed to get profile: " + e.getMessage());
        }
    }
    
    // Mark task as completed
    public TaskResponse completeTask(String taskId) throws Exception {
        if (authToken == null) {
            throw new Exception("Not authenticated. Please login first.");
        }
        
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("taskId", taskId);
        
        try {
            String responseBody = makeHttpRequest(
                BASE_URL + "/tasks/complete", 
                "POST", 
                gson.toJson(requestBody), 
                true
            );
            
            return gson.fromJson(responseBody, TaskResponse.class);
            
        } catch (Exception e) {
            throw new Exception("Failed to complete task: " + e.getMessage());
        }
    }
    
    // Check task answer
    public AnswerCheckResponse checkAnswer(String taskId, String code) throws Exception {
        if (authToken == null) {
            throw new Exception("Not authenticated. Please login first.");
        }
        
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("taskId", taskId);
        requestBody.addProperty("code", code);
        
        try {
            String responseBody = makeHttpRequest(
                BASE_URL + "/tasks/check-answer", 
                "POST", 
                gson.toJson(requestBody), 
                true
            );
            
            return gson.fromJson(responseBody, AnswerCheckResponse.class);
            
        } catch (Exception e) {
            throw new Exception("Failed to check answer: " + e.getMessage());
        }
    }
    
    // Get leaderboard
    public LeaderboardResponse getLeaderboard() throws Exception {
        try {
            String responseBody = makeHttpRequest(
                BASE_URL + "/leaderboard", 
                "GET", 
                null, 
                false
            );
            
            return gson.fromJson(responseBody, LeaderboardResponse.class);
            
        } catch (Exception e) {
            throw new Exception("Failed to get leaderboard: " + e.getMessage());
        }
    }
    
    public String getAuthToken() {
        return authToken;
    }
    
    public boolean isAuthenticated() {
        return authToken != null;
    }
    
    public void logout() {
        authToken = null;
    }
}

// Response classes for JSON parsing
class UserResponse {
    String message;
    String token;
    User user;
}

class User {
    String id;
    String username;
    String email;
    int totalPoints;
    int currentLevel;
    int competitionStreak;
    String[] completedTasks;
}

class ProfileResponse {
    User user;
}

class TaskResponse {
    String message;
    String[] completedTasks;
}

class LeaderboardEntry {
    String username;
    int totalPoints;
    int currentLevel;
    int competitionStreak;
    int competitionWins;
}

class LeaderboardResponse {
    LeaderboardEntry[] leaderboard;
}

class AnswerCheckResponse {
    boolean correct;
    String feedback;
    String[] detailedFeedback;
    int pointsEarned;
    int totalPoints;
}

class ErrorResponse {
    String error;
}