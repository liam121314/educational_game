import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

public class LoginApp extends Application {
    private APIClient apiClient;
    private User currentUser;
    
    @Override
    public void start(Stage primaryStage) {
        apiClient = new APIClient();
        
        primaryStage.setTitle("Educational Game - Login");
        primaryStage.setScene(createLoginScene(primaryStage));
        primaryStage.show();
    }
    
    private Scene createLoginScene(Stage stage) {
        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(25, 25, 25, 25));
        
        Label titleLabel = new Label("Educational Game Login");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        grid.add(titleLabel, 0, 0, 2, 1);
        
        Label userLabel = new Label("Username:");
        grid.add(userLabel, 0, 1);
        
        TextField userField = new TextField();
        grid.add(userField, 1, 1);
        
        Label pwLabel = new Label("Password:");
        grid.add(pwLabel, 0, 2);
        
        PasswordField pwBox = new PasswordField();
        grid.add(pwBox, 1, 2);
        
        Button loginBtn = new Button("Login");
        Button registerBtn = new Button("Register");
        
        VBox buttonBox = new VBox(10);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.getChildren().addAll(loginBtn, registerBtn);
        grid.add(buttonBox, 1, 3);
        
        Label messageLabel = new Label();
        messageLabel.setStyle("-fx-text-fill: red;");
        grid.add(messageLabel, 0, 4, 2, 1);
        
        // Login button action
        loginBtn.setOnAction(e -> {
            String username = userField.getText();
            String password = pwBox.getText();
            
            if (username.isEmpty() || password.isEmpty()) {
                messageLabel.setText("Please fill in all fields");
                return;
            }
            
            try {
                UserResponse response = apiClient.login(username, password);
                currentUser = response.user;
                messageLabel.setStyle("-fx-text-fill: green;");
                messageLabel.setText("Login successful!");

                // Switch to game scene
                stage.setScene(createGameScene(stage));

            } catch (Exception ex) {
                messageLabel.setStyle("-fx-text-fill: red;");
                messageLabel.setText("Login failed: " + ex.getMessage());
            }
        });
        
        // Register button action
        registerBtn.setOnAction(e -> {
            stage.setScene(createRegisterScene(stage));
        });
        
        return new Scene(grid, 400, 300);
    }
    
    private Scene createRegisterScene(Stage stage) {
        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(25, 25, 25, 25));
        
        Label titleLabel = new Label("Register New Account");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        grid.add(titleLabel, 0, 0, 2, 1);
        
        Label userLabel = new Label("Username:");
        grid.add(userLabel, 0, 1);
        TextField userField = new TextField();
        grid.add(userField, 1, 1);
        
        Label emailLabel = new Label("Email:");
        grid.add(emailLabel, 0, 2);
        TextField emailField = new TextField();
        grid.add(emailField, 1, 2);
        
        Label pwLabel = new Label("Password:");
        grid.add(pwLabel, 0, 3);
        PasswordField pwBox = new PasswordField();
        grid.add(pwBox, 1, 3);
        
        Button registerBtn = new Button("Register");
        Button backBtn = new Button("Back to Login");
        
        VBox buttonBox = new VBox(10);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.getChildren().addAll(registerBtn, backBtn);
        grid.add(buttonBox, 1, 4);
        
        Label messageLabel = new Label();
        grid.add(messageLabel, 0, 5, 2, 1);
        
        registerBtn.setOnAction(e -> {
            String username = userField.getText();
            String email = emailField.getText();
            String password = pwBox.getText();
            
            if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
                messageLabel.setStyle("-fx-text-fill: red;");
                messageLabel.setText("Please fill in all fields");
                return;
            }
            
            try {
                UserResponse response = apiClient.register(username, email, password);
                currentUser = response.user;
                messageLabel.setStyle("-fx-text-fill: green;");
                messageLabel.setText("Registration successful!");
                
                // Switch to game scene
                stage.setScene(createGameScene(stage));
                
            } catch (Exception ex) {
                messageLabel.setStyle("-fx-text-fill: red;");
                messageLabel.setText("Registration failed: " + ex.getMessage());
            }
        });
        
        backBtn.setOnAction(e -> {
            stage.setScene(createLoginScene(stage));
        });
        
        return new Scene(grid, 400, 350);
    }
    
    public Scene createGameScene(Stage stage) {
        VBox layout = new VBox(20);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        
        Label welcomeLabel = new Label("Educational Game Hub");
        welcomeLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Label playerLabel = new Label("Welcome back, " + currentUser.username + "!");
        playerLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: #495057;");

        Label statsLabel = new Label("Your Progress");
        statsLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #6c757d;");

        HBox statsBox = new HBox(30);
        statsBox.setAlignment(Pos.CENTER);

        VBox pointsBox = new VBox(5);
        pointsBox.setAlignment(Pos.CENTER);
        Label pointsCountLabel = new Label(String.valueOf(currentUser.totalPoints));
        pointsCountLabel.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #ffd700;");
        Label pointsTextLabel = new Label("Points");
        pointsTextLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #6c757d;");
        pointsBox.getChildren().addAll(pointsCountLabel, pointsTextLabel);

        VBox levelBox = new VBox(5);
        levelBox.setAlignment(Pos.CENTER);
        Label levelCountLabel = new Label(String.valueOf(currentUser.currentLevel));
        levelCountLabel.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #28a745;");
        Label levelTextLabel = new Label("Level");
        levelTextLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #6c757d;");
        levelBox.getChildren().addAll(levelCountLabel, levelTextLabel);

        VBox streakBox = new VBox(5);
        streakBox.setAlignment(Pos.CENTER);
        Label streakCountLabel = new Label(currentUser.competitionStreak + " day" + (currentUser.competitionStreak != 1 ? "s" : ""));
        streakCountLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #e67e22;");
        Label streakTextLabel = new Label("Competition Streak");
        streakTextLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #6c757d;");
        streakBox.getChildren().addAll(streakCountLabel, streakTextLabel);

        statsBox.getChildren().addAll(pointsBox, levelBox, streakBox);
        
        // Story Tasks Section
        Label storyLabel = new Label("Story Mode");
        storyLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        
        VBox storyTasks = new VBox(10);
        storyTasks.setAlignment(Pos.CENTER);
        
        // Chapter 1: Grocery Sorting
        Button groceryTaskBtn = new Button("Chapter 1: The Grocery Trip");
        groceryTaskBtn.setPrefWidth(300);
        groceryTaskBtn.setStyle(
            "-fx-background-color: #007bff; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 12 20 12 20; " +
            "-fx-cursor: hand; " +
            "-fx-background-radius: 8px;"
        );
        
        // Chapter 2: Budget Calculator
        Button budgetTaskBtn = new Button("Chapter 2: Budget Calculator");
        budgetTaskBtn.setPrefWidth(300);
        budgetTaskBtn.setStyle(
            "-fx-background-color: #6c757d; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 12 20 12 20; " +
            "-fx-cursor: hand; " +
            "-fx-background-radius: 8px;"
        );

        // Chapter 3: Binary Search - Lost Coursework
        Button binarySearchTaskBtn = new Button("Chapter 3: The Lost Coursework");
        binarySearchTaskBtn.setPrefWidth(300);
        binarySearchTaskBtn.setStyle(
            "-fx-background-color: #6f42c1; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 12 20 12 20; " +
            "-fx-cursor: hand; " +
            "-fx-background-radius: 8px;"
        );

        // Chapter 4: Tree Traversal - Course Prerequisites
        Button treeTraversalTaskBtn = new Button("Chapter 4: The Course Prerequisites");
        treeTraversalTaskBtn.setPrefWidth(300);
        treeTraversalTaskBtn.setStyle(
            "-fx-background-color: #20c997; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 12 20 12 20; " +
            "-fx-cursor: hand; " +
            "-fx-background-radius: 8px;"
        );

        storyTasks.getChildren().addAll(groceryTaskBtn, budgetTaskBtn, binarySearchTaskBtn, treeTraversalTaskBtn);

        // Competition Section
        Label competitionLabel = new Label("Competition Mode");
        competitionLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Button competitionBtn = new Button("LIVE COMPETITION");
        competitionBtn.setPrefWidth(300);
        competitionBtn.setStyle(
            "-fx-background-color: #dc3545; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 16px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 15 25 15 25; " +
            "-fx-cursor: hand; " +
            "-fx-background-radius: 8px;"
        );
        
        // Other Options
        Label otherLabel = new Label("Other Options");
        otherLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        HBox otherButtons = new HBox(15);
        otherButtons.setAlignment(Pos.CENTER);

        Button leaderboardBtn = new Button("Leaderboard");
        leaderboardBtn.setStyle(
            "-fx-background-color: #17a2b8; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand; " +
            "-fx-background-radius: 6px;"
        );
        
        Button logoutBtn = new Button("Logout");
        logoutBtn.setStyle(
            "-fx-background-color: #6c757d; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand; " +
            "-fx-background-radius: 6px;"
        );
        
        otherButtons.getChildren().addAll(leaderboardBtn, logoutBtn);
        
        Label messageLabel = new Label();
        
        // Button Actions
        groceryTaskBtn.setOnAction(e -> {
            TaskScreen taskScreen = new TaskScreen(stage, currentUser, apiClient, this);
            stage.setScene(taskScreen.createTaskScene());
        });
        
        budgetTaskBtn.setOnAction(e -> {
            BudgetTaskScreen budgetScreen = new BudgetTaskScreen(stage, currentUser, apiClient, this);
            stage.setScene(budgetScreen.createBudgetTaskScene());
        });

        binarySearchTaskBtn.setOnAction(e -> {
            BinarySearchTaskScreen binarySearchScreen = new BinarySearchTaskScreen(stage, currentUser, apiClient, this);
            stage.setScene(binarySearchScreen.createBinarySearchTaskScene());
        });

        treeTraversalTaskBtn.setOnAction(e -> {
            TreeTraversalTaskScreen treeScreen = new TreeTraversalTaskScreen(stage, currentUser, apiClient, this);
            stage.setScene(treeScreen.createTreeTraversalTaskScene());
        });

        competitionBtn.setOnAction(e -> {
            CompetitionScreen competitionScreen = new CompetitionScreen(stage, currentUser, apiClient, this);
            stage.setScene(competitionScreen.createCompetitionScene());
        });
        
        leaderboardBtn.setOnAction(e -> {
            try {
                LeaderboardResponse leaderboard = apiClient.getLeaderboard();
                stage.setScene(createLeaderboardScene(stage, leaderboard));
            } catch (Exception ex) {
                messageLabel.setStyle("-fx-text-fill: red;");
                messageLabel.setText("Failed to load leaderboard: " + ex.getMessage());
            }
        });
        
        logoutBtn.setOnAction(e -> {
            apiClient.logout();
            currentUser = null;
            stage.setScene(createLoginScene(stage));
        });
        
        layout.getChildren().addAll(
            welcomeLabel,
            playerLabel,
            new Separator(),
            statsLabel,
            statsBox,
            new Separator(),
            storyLabel,
            storyTasks,
            new Separator(),
            competitionLabel,
            competitionBtn,
            new Separator(),
            otherLabel,
            otherButtons,
            messageLabel
        );
        
        return new Scene(layout, 600, 700);
    }
    
    private Scene createLeaderboardScene(Stage stage, LeaderboardResponse leaderboard) {
        VBox layout = new VBox(15);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(25));
        
        Label titleLabel = new Label("Leaderboard - Top Players");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Label subtitleLabel = new Label("Ranked by Total Points");
        subtitleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #6c757d;");

        ListView<String> listView = new ListView<>();

        if (leaderboard != null && leaderboard.leaderboard != null) {
            for (int i = 0; i < leaderboard.leaderboard.length; i++) {
                LeaderboardEntry entry = leaderboard.leaderboard[i];
                String medal = i == 0 ? "1st" : i == 1 ? "2nd" : i == 2 ? "3rd" : (i + 1) + "th";
                String item = String.format("%s  %s  |  %d pts  |  Lv.%d  |  %d wins",
                    medal, entry.username, entry.totalPoints, entry.currentLevel,
                    entry.competitionWins);
                listView.getItems().add(item);
            }
        } else {
            listView.getItems().add("No leaderboard data available");
        }
        
        listView.setPrefHeight(300);
        
        Button backBtn = new Button("Back to Game");
        backBtn.setStyle(
            "-fx-background-color: #007bff; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 20 10 20; " +
            "-fx-cursor: hand; " +
            "-fx-background-radius: 6px;"
        );
        backBtn.setOnAction(e -> stage.setScene(createGameScene(stage)));
        
        layout.getChildren().addAll(titleLabel, subtitleLabel, listView, backBtn);
        
        return new Scene(layout, 500, 450);
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}