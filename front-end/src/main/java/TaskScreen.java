import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class TaskScreen {
    private Stage stage;
    private User currentUser;
    private APIClient apiClient;
    private LoginApp loginApp;
    
    public TaskScreen(Stage stage, User currentUser, APIClient apiClient, LoginApp loginApp) {
        this.stage = stage;
        this.currentUser = currentUser;
        this.apiClient = apiClient;
        this.loginApp = loginApp;
    }
    
    public Scene createTaskScene() {
        VBox mainLayout = new VBox(20);
        mainLayout.setAlignment(Pos.TOP_CENTER);
        mainLayout.setPadding(new Insets(30));
        mainLayout.setStyle("-fx-background-color: #f5f5f5;");
        
        // Story context
        Label storyTitle = new Label("Chapter 1: The Grocery Trip");
        storyTitle.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        
        TextArea storyText = new TextArea(
            "You're helping your friend John at the grocery store. " +
            "He just finished shopping and got his receipt, but he wants to track his spending better. " +
            "He asks you: \"Can you help me sort these items from most expensive to least expensive?\"\n\n" +
            "John hands you the receipt with these items:\n" +
            "- Milk: $3.50\n" +
            "- Bread: $2.20\n" +
            "- Eggs: $4.80\n" +
            "- Cheese: $6.30\n" +
            "- Apples: $3.10"
        );
        storyText.setWrapText(true);
        storyText.setEditable(false);
        storyText.setPrefHeight(200);
        storyText.setStyle("-fx-font-size: 14px;");
        
        // Enhanced task instruction
        Label taskLabel = new Label("Your Task: Sort the PREDEFINED grocery list by price (highest to lowest)");
        taskLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        taskLabel.setStyle("-fx-text-fill: #2c3e50;");

        // Show the predefined list that will be available to students
        Label listLabel = new Label("Predefined List Available to Your Code:");
        listLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        listLabel.setStyle("-fx-text-fill: #27ae60;");
        
        TextArea predefinedList = new TextArea(
            "// This list is already created for you - DO NOT recreate it!\n" +
            "List<GroceryItem> items = new ArrayList<>();\n" +
            "items.add(new GroceryItem(\"Milk\", 3.50));      // Index 0\n" +
            "items.add(new GroceryItem(\"Bread\", 2.20));     // Index 1\n" +
            "items.add(new GroceryItem(\"Eggs\", 4.80));      // Index 2\n" +
            "items.add(new GroceryItem(\"Cheese\", 6.30));    // Index 3\n" +
            "items.add(new GroceryItem(\"Apples\", 3.10));    // Index 4\n\n" +
            "// Goal: Rearrange to: Cheese(6.30) → Eggs(4.80) → Milk(3.50) → Apples(3.10) → Bread(2.20)\n" +
            "// You can only write sorting logic - this list is provided automatically!"
        );
        predefinedList.setEditable(false);
        predefinedList.setPrefHeight(140);
        predefinedList.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 12px; -fx-background-color: #e8f5e8; -fx-border-color: #27ae60;");
        

        // Code input area
        Label codeLabel = new Label("Write your Java sorting code here:");
        codeLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        
        TextArea codeInput = new TextArea();
        codeInput.setPromptText(
            "// The 'items' list is already provided with 5 grocery items\n" +
            "// Write ONLY the sorting logic using nested for loops\n\n"
        );
        codeInput.setPrefHeight(280);
        codeInput.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 13px;");
        
        // Buttons
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        
        Button submitBtn = new Button("Submit Answer");
        submitBtn.setStyle(
            "-fx-background-color: #3498db; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand;"
        );
        
        Button hintBtn = new Button("Get Hint");
        hintBtn.setStyle(
            "-fx-background-color: #95a5a6; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand;"
        );
        
        Button backBtn = new Button("Back to Menu");
        backBtn.setStyle(
            "-fx-background-color: #e74c3c; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand;"
        );
        
        buttonBox.getChildren().addAll(submitBtn, hintBtn, backBtn);
        
        // Feedback label
        Label feedbackLabel = new Label();
        feedbackLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        feedbackLabel.setWrapText(true);
        
        // Button actions
        submitBtn.setOnAction(e -> {
            String code = codeInput.getText().trim();
            if (code.isEmpty()) {
                feedbackLabel.setStyle("-fx-text-fill: red;");
                feedbackLabel.setText("Please write some sorting code before submitting!");
                return;
            }
            
            // Submit code to server for checking with enhanced anti-cheat validation
            try {
                AnswerCheckResponse response = apiClient.checkAnswer("grocery_sorting_task", code);
                
                if (response.correct) {
                    feedbackLabel.setStyle("-fx-text-fill: green;");
                    String message = response.feedback + "\n\n";

                    // Show detailed feedback
                    for (String detail : response.detailedFeedback) {
                        message += detail + "\n";
                    }

                    if (response.pointsEarned > 0) {
                        message += "\n+100 points! Total: " + response.totalPoints + " pts";
                        currentUser.totalPoints = response.totalPoints;
                    }

                    feedbackLabel.setText(message);

                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Success!");
                    alert.setHeaderText("Task Completed!");
                    alert.setContentText("You've successfully completed the grocery sorting task!\n" +
                                        (response.pointsEarned > 0 ? "+100 points earned!" : "Already completed - no extra points."));
                    alert.showAndWait();
                    
                } else {
                    feedbackLabel.setStyle("-fx-text-fill: #d35400;");
                    String message = response.feedback + "\n\n";

                    // Show detailed feedback
                    for (String detail : response.detailedFeedback) {
                        message += detail + "\n";
                    }

                    message += "\nTry again! Remember: no hardcoding, use proper sorting with nested loops!";
                    feedbackLabel.setText(message);
                }
                
            } catch (Exception ex) {
                feedbackLabel.setStyle("-fx-text-fill: red;");
                feedbackLabel.setText("Error checking answer: " + ex.getMessage());
            }
        });
        
        hintBtn.setOnAction(e -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Hint");
            alert.setHeaderText("Need some help?");
            alert.setContentText(
                "REMEMBER: You can ONLY write sorting logic - the list is already provided!\n\n" +
                "DO NOT:\n" +
                "- Create new GroceryItem objects\n" +
                "- Use items.add() to add items\n" +
                "- Hardcode items in sorted order\n" +
                "- Use Collections.sort() or built-in sorting\n\n" +
                "DO:\n" +
                "1. Use nested for loops (outer and inner loop)\n" +
                "2. Compare prices: if (items.get(j).price < items.get(j+1).price)\n" +
                "3. Swap items using a temp variable:\n" +
                "   GroceryItem temp = items.get(j);\n" +
                "   items.set(j, items.get(j+1));\n" +
                "   items.set(j+1, temp);\n" +
                "4. Sort from highest to lowest price!\n\n" +
                "Tip: This is called 'Bubble Sort' - compare adjacent items and swap if needed!"
            );
            alert.showAndWait();
        });
        
        backBtn.setOnAction(e -> {
            // Return to game menu with leaderboard and logout buttons
            stage.setScene(loginApp.createGameScene(stage));
        });
        
        // User info header
        HBox userInfo = new HBox(10);
        userInfo.setAlignment(Pos.CENTER_RIGHT);
        Label userLabel = new Label("Player: " + currentUser.username + " | Points: " + currentUser.totalPoints);
        userLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 12));
        userInfo.getChildren().add(userLabel);
        
        // Add everything to main layout
        mainLayout.getChildren().addAll(
            userInfo,
            storyTitle,
            storyText,
            new Separator(),
            taskLabel,
            listLabel,
            predefinedList,
            codeLabel,
            codeInput,
            buttonBox,
            feedbackLabel
        );
        
        ScrollPane scrollPane = new ScrollPane(mainLayout);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #f5f5f5;");
        
        return new Scene(scrollPane, 900, 900);
    }
}