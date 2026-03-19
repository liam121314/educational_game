import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class BinarySearchTaskScreen {
    private Stage stage;
    private User currentUser;
    private APIClient apiClient;
    private LoginApp loginApp;

    public BinarySearchTaskScreen(Stage stage, User currentUser, APIClient apiClient, LoginApp loginApp) {
        this.stage = stage;
        this.currentUser = currentUser;
        this.apiClient = apiClient;
        this.loginApp = loginApp;
    }

    public Scene createBinarySearchTaskScene() {
        VBox mainLayout = new VBox(20);
        mainLayout.setAlignment(Pos.TOP_CENTER);
        mainLayout.setPadding(new Insets(30));
        mainLayout.setStyle("-fx-background-color: #f8f9fa;");

        // Story continuation
        Label storyTitle = new Label("Chapter 3: The Lost Coursework");
        storyTitle.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        storyTitle.setStyle("-fx-text-fill: #2c3e50;");

        TextArea storyText = new TextArea(
            "A few days after helping John with his budget, you meet him again in the CS lab. " +
            "He looks concerned, holding a stack of papers.\n\n" +
            "\"I found this coursework lying on a desk,\" John explains. \"Someone must have left it behind. " +
            "I want to return it, but there's no name on it - only a student ID: 220045678.\"\n\n" +
            "John pulls up the CS department's student database on his laptop. " +
            "\"The student IDs are sorted in order. There are hundreds of students though... " +
            "checking one by one would take forever!\"\n\n" +
            "You remember learning about Binary Search in your algorithms class. " +
            "\"I can help! With binary search, we can find the ID much faster by repeatedly " +
            "dividing the search space in half!\""
        );
        storyText.setWrapText(true);
        storyText.setEditable(false);
        storyText.setPrefHeight(220);
        storyText.setStyle("-fx-font-size: 14px; -fx-background-color: #e8f4fd;");

        // Task instruction
        Label taskLabel = new Label("Your Task: Use Binary Search to find the student ID in the sorted list");
        taskLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        taskLabel.setStyle("-fx-text-fill: #2c3e50;");

        // Show the predefined data
        Label dataLabel = new Label("CS Student ID Database (Predefined - Sorted):");
        dataLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        dataLabel.setStyle("-fx-text-fill: #27ae60;");

        TextArea predefinedData = new TextArea(
            "// This sorted array and target are already provided - DO NOT recreate them!\n" +
            "int[] studentIds = {\n" +
            "    210012345, 210034567, 210056789, 210078901,\n" +
            "    220011111, 220022222, 220033333, 220045678,\n" +
            "    220056789, 220067890, 220078901, 220089012,\n" +
            "    230012345, 230023456, 230034567, 230045678\n" +
            "};\n\n" +
            "int targetId = 220045678;  // The ID on the lost coursework\n" +
            "int foundIndex = -1;       // Store your result here\n" +
            "int searchSteps = 0;       // Increment this in your while loop!\n\n" +
            "// Goal: Find the INDEX where targetId is located using BINARY SEARCH\n" +
            "// Expected result: foundIndex = 7, searchSteps should be ~4 (not 8+!)"
        );
        predefinedData.setEditable(false);
        predefinedData.setPrefHeight(180);
        predefinedData.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 12px; -fx-background-color: #e8f5e8; -fx-border-color: #27ae60;");

        // Code input area
        Label codeLabel = new Label("Write your Binary Search code here:");
        codeLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 14));

        TextArea codeInput = new TextArea();
        codeInput.setPromptText(
            "// Implement binary search to find targetId in studentIds array\n" +
            "// Store the result in 'foundIndex' variable (already declared)\n" +
            "// Increment 'searchSteps' in your while loop to track iterations\n\n" +
            "int left = 0;\n" +
            "int right = studentIds.length - 1;\n\n" +
            "while (left <= right) {\n" +
            "    searchSteps++;  // Track how many iterations\n" +
            "    // Your binary search logic here...\n" +
            "}\n"
        );
        codeInput.setPrefHeight(300);
        codeInput.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 13px;");

        // Buttons
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);

        Button submitBtn = new Button("Search for Student");
        submitBtn.setStyle(
            "-fx-background-color: #28a745; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand;"
        );

        Button hintBtn = new Button("Get Hint");
        hintBtn.setStyle(
            "-fx-background-color: #17a2b8; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand;"
        );

        Button exampleBtn = new Button("Show Example");
        exampleBtn.setStyle(
            "-fx-background-color: #ffc107; " +
            "-fx-text-fill: black; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand;"
        );

        Button backBtn = new Button("Back to Menu");
        backBtn.setStyle(
            "-fx-background-color: #dc3545; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand;"
        );

        buttonBox.getChildren().addAll(submitBtn, hintBtn, exampleBtn, backBtn);

        // Feedback label
        Label feedbackLabel = new Label();
        feedbackLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        feedbackLabel.setWrapText(true);

        // Button actions
        submitBtn.setOnAction(e -> {
            String code = codeInput.getText().trim();
            if (code.isEmpty()) {
                feedbackLabel.setStyle("-fx-text-fill: red;");
                feedbackLabel.setText("Please write some binary search code before submitting!");
                return;
            }

            try {
                AnswerCheckResponse response = apiClient.checkAnswer("binary_search_task", code);

                if (response.correct) {
                    feedbackLabel.setStyle("-fx-text-fill: green;");
                    String message = response.feedback + "\n\n";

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
                    alert.setHeaderText("Student Found!");
                    alert.setContentText("You've successfully found the student ID using binary search!\n" +
                        "John can now return the coursework to its owner.\n" +
                        (response.pointsEarned > 0 ? "+100 points earned!" : "Already completed - no extra points."));
                    alert.showAndWait();

                } else {
                    feedbackLabel.setStyle("-fx-text-fill: #d35400;");
                    String message = response.feedback + "\n\n";

                    for (String detail : response.detailedFeedback) {
                        message += detail + "\n";
                    }

                    message += "\nTry again! Remember to use proper binary search with left, right, and mid pointers!";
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
            alert.setHeaderText("Need help with binary search?");
            alert.setContentText(
                "REMEMBER: The array is already SORTED - that's why binary search works!\n\n" +
                "DO NOT:\n" +
                "- Use a linear search (checking every element)\n" +
                "- Use Arrays.binarySearch() or built-in methods\n" +
                "- Hardcode the answer (foundIndex = 7)\n\n" +
                "DO:\n" +
                "1. Set up left and right pointers (boundaries)\n" +
                "2. Use a while loop (while left <= right)\n" +
                "3. Increment searchSteps++ at the START of each loop iteration\n" +
                "4. Calculate mid point: mid = left + (right - left) / 2\n" +
                "5. Compare studentIds[mid] with targetId:\n" +
                "   - If equal: found it! Set foundIndex = mid\n" +
                "   - If target < mid value: search LEFT half\n" +
                "   - If target > mid value: search RIGHT half\n\n" +
                "Note: Binary search on 16 elements takes ~4 steps (log2(16)=4).\n" +
                "If you take 8+ steps, you're doing linear search!"
            );
            alert.showAndWait();
        });

        exampleBtn.setOnAction(e -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Example Code Structure");
            alert.setHeaderText("Here's the structure of binary search:");
            alert.setContentText(
                "int left = 0;\n" +
                "int right = studentIds.length - 1;\n\n" +
                "while (left <= right) {\n" +
                "    searchSteps++;  // Count iterations!\n" +
                "    int mid = left + (right - left) / 2;\n" +
                "    \n" +
                "    if (studentIds[mid] == targetId) {\n" +
                "        foundIndex = mid;\n" +
                "        break;  // Found it!\n" +
                "    } else if (studentIds[mid] < targetId) {\n" +
                "        // Target is in RIGHT half\n" +
                "        left = mid + 1;\n" +
                "    } else {\n" +
                "        // Target is in LEFT half\n" +
                "        right = mid - 1;\n" +
                "    }\n" +
                "}\n\n" +
                "Note: foundIndex & searchSteps are already declared!"
            );
            alert.showAndWait();
        });

        backBtn.setOnAction(e -> {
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
            dataLabel,
            predefinedData,
            codeLabel,
            codeInput,
            buttonBox,
            feedbackLabel
        );

        ScrollPane scrollPane = new ScrollPane(mainLayout);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #f8f9fa;");

        return new Scene(scrollPane, 950, 1000);
    }
}
