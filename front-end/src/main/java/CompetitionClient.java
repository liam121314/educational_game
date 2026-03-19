import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.emitter.Emitter;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URISyntaxException;

public class CompetitionClient {
    private Socket socket;
    private String authToken;
    private CompetitionListener listener;
    
    public interface CompetitionListener {
        void onQueueJoined();
        void onMatchFound(String roomId, String opponent, String displayText, String codeTemplate);
        void onPlayerSubmitted(String username, boolean isYou);
        void onAnswerResult(boolean correct, String feedback, String[] detailedFeedback);
        void onCompetitionEnded(String winner, boolean isWinner, String message, int newTotalPoints);
        void onOpponentLeft(String message, int newTotalPoints);
        void onChatMessage(String username, String message);
        void onError(String message);
    }
    
    public CompetitionClient(String serverUrl, String authToken) throws URISyntaxException {
        this.authToken = authToken;
        this.socket = IO.socket(serverUrl);
        setupListeners();
    }
    
    private void setupListeners() {
        socket.on(Socket.EVENT_CONNECT, new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                System.out.println("Connected to competition server");
            }
        });
        
        socket.on("queue-joined", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                if (listener != null) {
                    listener.onQueueJoined();
                }
            }
        });
        
        socket.on("match-found", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                if (listener != null && args.length > 0) {
                    try {
                        JsonObject data = JsonParser.parseString(args[0].toString()).getAsJsonObject();
                        String roomId = data.get("roomId").getAsString();
                        String opponent = data.get("opponent").getAsString();
                        String displayText = data.get("displayText").getAsString();
                        String codeTemplate = data.get("codeTemplate").getAsString();
                        listener.onMatchFound(roomId, opponent, displayText, codeTemplate);
                    } catch (Exception e) {
                        System.err.println("Error parsing match-found data: " + e.getMessage());
                        if (listener != null) {
                            listener.onError("Failed to parse match data");
                        }
                    }
                }
            }
        });
        
        socket.on("player-submitted", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                if (listener != null && args.length > 0) {
                    try {
                        JsonObject data = JsonParser.parseString(args[0].toString()).getAsJsonObject();
                        String username = data.get("username").getAsString();
                        boolean isYou = data.get("isYou").getAsBoolean();
                        listener.onPlayerSubmitted(username, isYou);
                    } catch (Exception e) {
                        System.err.println("Error parsing player-submitted data: " + e.getMessage());
                    }
                }
            }
        });
        
        socket.on("answer-result", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                if (listener != null && args.length > 0) {
                    try {
                        JsonObject data = JsonParser.parseString(args[0].toString()).getAsJsonObject();
                        boolean correct = data.get("correct").getAsBoolean();
                        String feedback = data.get("feedback").getAsString();
                        String[] detailedFeedback = new com.google.gson.Gson()
                            .fromJson(data.get("detailedFeedback"), String[].class);
                        listener.onAnswerResult(correct, feedback, detailedFeedback);
                    } catch (Exception e) {
                        System.err.println("Error parsing answer-result data: " + e.getMessage());
                    }
                }
            }
        });
        
        socket.on("competition-ended", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                if (listener != null && args.length > 0) {
                    try {
                        JsonObject data = JsonParser.parseString(args[0].toString()).getAsJsonObject();
                        String winner = data.get("winner").getAsString();
                        boolean isWinner = data.get("isWinner").getAsBoolean();
                        String message = data.get("message").getAsString();
                        int newTotalPoints = data.has("newTotalPoints") && !data.get("newTotalPoints").isJsonNull()
                            ? data.get("newTotalPoints").getAsInt() : -1;
                        listener.onCompetitionEnded(winner, isWinner, message, newTotalPoints);
                    } catch (Exception e) {
                        System.err.println("Error parsing competition-ended data: " + e.getMessage());
                    }
                }
            }
        });

        socket.on("opponent-left", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                if (listener != null && args.length > 0) {
                    try {
                        JsonObject data = JsonParser.parseString(args[0].toString()).getAsJsonObject();
                        String message = data.get("message").getAsString();
                        int newTotalPoints = data.has("newTotalPoints") && !data.get("newTotalPoints").isJsonNull()
                            ? data.get("newTotalPoints").getAsInt() : -1;
                        listener.onOpponentLeft(message, newTotalPoints);
                    } catch (Exception e) {
                        System.err.println("Error parsing opponent-left data: " + e.getMessage());
                    }
                }
            }
        });

        // Handle opponent disconnection (additional event from server)
        socket.on("opponent-disconnected", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                if (listener != null && args.length > 0) {
                    try {
                        JsonObject data = JsonParser.parseString(args[0].toString()).getAsJsonObject();
                        String message = data.get("message").getAsString();
                        int newTotalPoints = data.has("newTotalPoints") && !data.get("newTotalPoints").isJsonNull()
                            ? data.get("newTotalPoints").getAsInt() : -1;
                        listener.onOpponentLeft(message, newTotalPoints);
                    } catch (Exception e) {
                        System.err.println("Error parsing opponent-disconnected data: " + e.getMessage());
                    }
                }
            }
        });
        
        socket.on("chat-message", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                if (listener != null && args.length > 0) {
                    try {
                        JsonObject data = JsonParser.parseString(args[0].toString()).getAsJsonObject();
                        String username = data.get("username").getAsString();
                        String message = data.get("message").getAsString();
                        listener.onChatMessage(username, message);
                    } catch (Exception e) {
                        System.err.println("Error parsing chat-message data: " + e.getMessage());
                    }
                }
            }
        });

        socket.on("error", new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                if (listener != null && args.length > 0) {
                    try {
                        JsonObject data = JsonParser.parseString(args[0].toString()).getAsJsonObject();
                        String message = data.get("message").getAsString();
                        listener.onError(message);
                    } catch (Exception e) {
                        listener.onError("Unknown error occurred");
                    }
                }
            }
        });
        
        socket.on(Socket.EVENT_CONNECT_ERROR, new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                System.err.println("Connection error: " + (args.length > 0 ? args[0] : "Unknown"));
                if (listener != null) {
                    listener.onError("Connection failed");
                }
            }
        });
        
        socket.on(Socket.EVENT_DISCONNECT, new Emitter.Listener() {
            @Override
            public void call(Object... args) {
                System.out.println("Disconnected from server");
            }
        });
    }
    
    public void setListener(CompetitionListener listener) {
        this.listener = listener;
    }
    
    public void connect() {
        socket.connect();
    }
    
    public void joinCompetition() {
        JsonObject data = new JsonObject();
        data.addProperty("token", authToken);
        // FIXED: Send as JsonObject, not string
        socket.emit("join-competition", data);
    }
    
    public void submitAnswer(String roomId, String code) {
        JsonObject data = new JsonObject();
        data.addProperty("roomId", roomId);
        data.addProperty("code", code);
        data.addProperty("token", authToken);
        // FIXED: Send as JsonObject, not string
        socket.emit("submit-competition-answer", data);
    }
    
    public void sendChatMessage(String roomId, String username, String message) {
        JsonObject data = new JsonObject();
        data.addProperty("roomId", roomId);
        data.addProperty("username", username);
        data.addProperty("message", message);
        socket.emit("chat-message", data);
    }

    public void leaveCompetition(String roomId) {
        JsonObject data = new JsonObject();
        data.addProperty("roomId", roomId);
        // FIXED: Send as JsonObject, not string
        socket.emit("leave-competition", data);
    }
    
    public void disconnect() {
        if (socket != null) {
            socket.disconnect();
        }
    }
}