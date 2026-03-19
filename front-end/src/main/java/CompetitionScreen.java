import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class CompetitionScreen {
    private Stage stage;
    private User currentUser;
    private APIClient apiClient;
    private LoginApp loginApp;
    private CompetitionClient competitionClient;
    
    private String currentRoomId;
    private String opponentName;
    private Label statusLabel;
    private TextArea taskDescription;
    private TextArea codeInput;
    private Button submitBtn;
    private Label feedbackLabel;
    private ListView<String> chatListView;
    private TextField chatInputField;
    private Button sendChatBtn;
    
    public CompetitionScreen(Stage stage, User currentUser, APIClient apiClient, LoginApp loginApp) {
        this.stage = stage;
        this.currentUser = currentUser;
        this.apiClient = apiClient;
        this.loginApp = loginApp;
    }
    
    public Scene createCompetitionScene() {
        VBox mainLayout = new VBox(20);
        mainLayout.setAlignment(Pos.TOP_CENTER);
        mainLayout.setPadding(new Insets(30));
        mainLayout.setStyle("-fx-background-color: #f0f0f0;");
        
        Label titleLabel = new Label("LIVE COMPETITION MODE");
        titleLabel.setFont(Font.font("Arial", FontWeight.BOLD, 28));
        titleLabel.setStyle("-fx-text-fill: #e74c3c;");
        
        statusLabel = new Label("Searching for opponent...");
        statusLabel.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        statusLabel.setStyle("-fx-text-fill: #3498db;");
        
        Label opponentLabel = new Label("Opponent: Waiting...");
        opponentLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 16));
        
        // Task description (updated dynamically when match is found)
        taskDescription = new TextArea("Waiting for match... The challenge will appear here.");
        taskDescription.setEditable(false);
        taskDescription.setPrefHeight(200);
        taskDescription.setStyle("-fx-font-size: 14px;");
        
        // Code editor
        Label codeLabel = new Label("Your Code:");
        codeLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        
        codeInput = new TextArea();
        codeInput.setPromptText("Your code will appear here when the match starts...");
        codeInput.setPrefHeight(300);
        codeInput.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 13px;");
        codeInput.setDisable(true); // Disabled until match found
        
        // Buttons
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        
        submitBtn = new Button("Submit Answer");
        submitBtn.setStyle(
            "-fx-background-color: #27ae60; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 16px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 15 30 15 30; " +
            "-fx-cursor: hand;"
        );
        submitBtn.setDisable(true);
        
        Button cancelBtn = new Button("Leave Competition");
        cancelBtn.setStyle(
            "-fx-background-color: #e74c3c; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand;"
        );
        
        buttonBox.getChildren().addAll(submitBtn, cancelBtn);
        
        // Feedback
        feedbackLabel = new Label();
        feedbackLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        feedbackLabel.setWrapText(true);

        // Chat panel
        Label chatLabel = new Label("Chat with Opponent:");
        chatLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        chatLabel.setStyle("-fx-text-fill: #2c3e50;");

        chatListView = new ListView<>();
        chatListView.setPrefHeight(150);
        chatListView.setStyle("-fx-font-size: 13px;");
        chatListView.setDisable(true); // Enabled when match found

        HBox chatInputBox = new HBox(8);
        chatInputBox.setAlignment(Pos.CENTER);
        chatInputField = new TextField();
        chatInputField.setPromptText("Type a message...");
        chatInputField.setPrefWidth(550);
        chatInputField.setDisable(true);

        sendChatBtn = new Button("Send");
        sendChatBtn.setStyle(
            "-fx-background-color: #17a2b8; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 13px; " +
            "-fx-padding: 8 15 8 15; " +
            "-fx-cursor: hand;"
        );
        sendChatBtn.setDisable(true);
        chatInputBox.getChildren().addAll(chatInputField, sendChatBtn);

        sendChatBtn.setOnAction(e -> {
            String msg = chatInputField.getText().trim();
            if (!msg.isEmpty() && currentRoomId != null && competitionClient != null) {
                competitionClient.sendChatMessage(currentRoomId, currentUser.username, msg);
                chatInputField.clear();
            }
        });
        chatInputField.setOnAction(e -> sendChatBtn.fire());

        mainLayout.getChildren().addAll(
            titleLabel,
            statusLabel,
            opponentLabel,
            new Separator(),
            taskDescription,
            codeLabel,
            codeInput,
            buttonBox,
            feedbackLabel,
            new Separator(),
            chatLabel,
            chatListView,
            chatInputBox
        );

        
        ScrollPane scrollPane = new ScrollPane(mainLayout);
        scrollPane.setFitToWidth(true);
        
        // Initialize competition client
        try {
            competitionClient = new CompetitionClient("http://localhost:3000", apiClient.getAuthToken());
            setupCompetitionListeners(opponentLabel);
            competitionClient.connect();
            competitionClient.joinCompetition();
        } catch (Exception e) {
            statusLabel.setText("Error connecting to competition server");
            statusLabel.setStyle("-fx-text-fill: red;");
        }
        
        // Button actions
        submitBtn.setOnAction(e -> {
            String code = codeInput.getText().trim();
            if (code.isEmpty()) {
                feedbackLabel.setStyle("-fx-text-fill: red;");
                feedbackLabel.setText("Please write some code first!");
                return;
            }
            
            if (currentRoomId != null) {
                competitionClient.submitAnswer(currentRoomId, code);
                submitBtn.setDisable(true);
                feedbackLabel.setText("Submitting...");
            }
        });
        
        cancelBtn.setOnAction(e -> {
            if (competitionClient != null) {
                if (currentRoomId != null) {
                    competitionClient.leaveCompetition(currentRoomId);
                }
                competitionClient.disconnect();
            }
            stage.setScene(loginApp.createGameScene(stage));
        });
        
        return new Scene(scrollPane, 900, 800);
    }
    
    private void setupCompetitionListeners(Label opponentLabel) {
        competitionClient.setListener(new CompetitionClient.CompetitionListener() {
            @Override
            public void onQueueJoined() {
                Platform.runLater(() -> {
                    statusLabel.setText("In queue... waiting for opponent...");
                });
            }

            @Override
            public void onMatchFound(String roomId, String opponent, String displayText, String codeTemplate) {
                Platform.runLater(() -> {
                    currentRoomId = roomId;
                    opponentName = opponent;
                    statusLabel.setText("MATCH FOUND! START CODING!");
                    statusLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-size: 20px;");
                    opponentLabel.setText("Opponent: " + opponent);
                    taskDescription.setText(displayText);
                    codeInput.setText(codeTemplate);
                    codeInput.setDisable(false);
                    submitBtn.setDisable(false);
                    chatListView.setDisable(false);
                    chatInputField.setDisable(false);
                    sendChatBtn.setDisable(false);

                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Match Found!");
                    alert.setHeaderText("Your opponent: " + opponent);
                    alert.setContentText("First correct answer wins! Good luck!\nYou can chat with your opponent below.");
                    alert.show();
                });
            }
            
            @Override
            public void onPlayerSubmitted(String username, boolean isYou) {
                Platform.runLater(() -> {
                    String message = isYou ? "You submitted your answer!" : opponentName + " submitted their answer!";
                    feedbackLabel.setStyle("-fx-text-fill: blue;");
                    feedbackLabel.setText(message);
                });
            }
            
            @Override
            public void onAnswerResult(boolean correct, String feedback, String[] detailedFeedback) {
                Platform.runLater(() -> {
                    if (!correct) {
                        submitBtn.setDisable(false);
                        feedbackLabel.setStyle("-fx-text-fill: #d35400;");
                        String message = feedback + "\n\n";
                        for (String detail : detailedFeedback) {
                            message += detail + "\n";
                        }
                        message += "\nTry again! Your opponent is still coding...";
                        feedbackLabel.setText(message);
                    }
                });
            }
            
            @Override
            public void onCompetitionEnded(String winner, boolean isWinner, String message, int newTotalPoints) {
                Platform.runLater(() -> {
                    codeInput.setDisable(true);
                    submitBtn.setDisable(true);
                    if (newTotalPoints >= 0) {
                        currentUser.totalPoints = newTotalPoints;
                    }
                    Alert alert = new Alert(
                        isWinner ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING
                    );
                    alert.setTitle("Competition Ended!");
                    alert.setHeaderText(isWinner ? "YOU WON!" : "You Lost");
                    alert.setContentText(message + (newTotalPoints >= 0 ? "\nTotal Points: " + newTotalPoints : ""));
                    alert.showAndWait();
                    stage.setScene(loginApp.createGameScene(stage));
                });
            }

            @Override
            public void onOpponentLeft(String message, int newTotalPoints) {
                Platform.runLater(() -> {
                    if (newTotalPoints >= 0) {
                        currentUser.totalPoints = newTotalPoints;
                    }
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Opponent Left");
                    alert.setHeaderText("Victory by Default!");
                    alert.setContentText(message + (newTotalPoints >= 0 ? "\nTotal Points: " + newTotalPoints : ""));
                    alert.showAndWait();
                    stage.setScene(loginApp.createGameScene(stage));
                });
            }
            
            @Override
            public void onChatMessage(String username, String message) {
                Platform.runLater(() -> {
                    chatListView.getItems().add(username + ": " + message);
                    chatListView.scrollTo(chatListView.getItems().size() - 1);
                });
            }

            @Override
            public void onError(String message) {
                Platform.runLater(() -> {
                    feedbackLabel.setStyle("-fx-text-fill: red;");
                    feedbackLabel.setText("Error: " + message);
                });
            }
        });
    }
}
