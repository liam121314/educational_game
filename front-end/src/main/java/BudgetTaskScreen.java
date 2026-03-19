import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class BudgetTaskScreen {
    private Stage stage;
    private User currentUser;
    private APIClient apiClient;
    private LoginApp loginApp;
    
    public BudgetTaskScreen(Stage stage, User currentUser, APIClient apiClient, LoginApp loginApp) {
        this.stage = stage;
        this.currentUser = currentUser;
        this.apiClient = apiClient;
        this.loginApp = loginApp;
    }
    
    public Scene createBudgetTaskScene() {
        VBox mainLayout = new VBox(20);
        mainLayout.setAlignment(Pos.TOP_CENTER);
        mainLayout.setPadding(new Insets(30));
        mainLayout.setStyle("-fx-background-color: #f8f9fa;");
        
        // Story continuation
        Label storyTitle = new Label("Chapter 2: The Budget Calculator");
        storyTitle.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        storyTitle.setStyle("-fx-text-fill: #2c3e50;");
        
        TextArea storyText = new TextArea(
            "A week has passed since you helped John sort his grocery receipt. " +
            "John approaches you again, looking worried about his finances.\n\n" +
            "\"Hey, thanks to your sorting help, I realized I'm spending way too much!\" John says. " +
            "\"I'm a university student on a tight budget, but I keep overspending. " +
            "Could you help me create a budget tracker? I want to see how much I'm spending " +
            "in different categories like food, transport, entertainment, and supplies.\"\n\n" +
            "John shows you his expense receipts from last week and his weekly budget limits:\n" +
            "- Food Budget: $40.00/week\n" +
            "- Transport Budget: $15.00/week\n" +
            "- Entertainment Budget: $25.00/week\n" +
            "- Supplies Budget: $12.00/week"
        );
        storyText.setWrapText(true);
        storyText.setEditable(false);
        storyText.setPrefHeight(220);
        storyText.setStyle("-fx-font-size: 14px; -fx-background-color: #e8f4fd;");
        
        // Task instruction
        Label taskLabel = new Label("Your Task: Use HashMaps to calculate spending by category and check budget status");
        taskLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        taskLabel.setStyle("-fx-text-fill: #2c3e50;");

        // Show the predefined expense data
        Label expenseLabel = new Label("John's Expense List & Budget Limits (Predefined Data):");
        expenseLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        expenseLabel.setStyle("-fx-text-fill: #27ae60;");

        TextArea predefinedExpenses = new TextArea(
            "// EXPENSES - Already created for you (DO NOT recreate!)\n" +
            "List<Expense> expenses = new ArrayList<>();\n" +
            "expenses.add(new Expense(\"Lunch at cafeteria\", \"food\", 8.50));\n" +
            "expenses.add(new Expense(\"Bus ticket\", \"transport\", 2.30));\n" +
            "expenses.add(new Expense(\"Coffee with friends\", \"food\", 4.20));\n" +
            "expenses.add(new Expense(\"Movie ticket\", \"entertainment\", 12.00));\n" +
            "expenses.add(new Expense(\"Notebook\", \"supplies\", 3.75));\n" +
            "expenses.add(new Expense(\"Dinner ingredients\", \"food\", 15.60));\n" +
            "expenses.add(new Expense(\"Uber ride\", \"transport\", 8.90));\n" +
            "expenses.add(new Expense(\"Gaming subscription\", \"entertainment\", 9.99));\n" +
            "expenses.add(new Expense(\"Pens and pencils\", \"supplies\", 5.40));\n" +
            "expenses.add(new Expense(\"Snacks\", \"food\", 6.25));\n\n" +
            "// BUDGET LIMITS - Already created for you (DO NOT modify!)\n" +
            "HashMap<String, Double> budgetLimits = new HashMap<>();\n" +
            "budgetLimits.put(\"food\", 40.0);\n" +
            "budgetLimits.put(\"transport\", 15.0);\n" +
            "budgetLimits.put(\"entertainment\", 25.0);\n" +
            "budgetLimits.put(\"supplies\", 12.0);\n\n" +
            "// YOUR TASK: Create a categoryTotals HashMap and calculate totals using loops!"
        );
        predefinedExpenses.setEditable(false);
        predefinedExpenses.setPrefHeight(220);
        predefinedExpenses.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 11px; -fx-background-color: #e8f5e8; -fx-border-color: #27ae60;");
        
        // Code input area
        Label codeLabel = new Label("Write your Java budget calculation code here:");
        codeLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        
        TextArea codeInput = new TextArea();
        codeInput.setPromptText(
            "// Step 1: Create a HashMap to track category totals\n" +
            "HashMap<String, Double> categoryTotals = new HashMap<>();\n" +
            "categoryTotals.put(\"food\", 0.0);\n" +
            "categoryTotals.put(\"transport\", 0.0);\n" +
            "categoryTotals.put(\"entertainment\", 0.0);\n" +
            "categoryTotals.put(\"supplies\", 0.0);\n\n" +
            "// Step 2: Loop through expenses and update totals using .get() and .put()\n\n" +
            "// Step 3: Loop through categoryTotals.keySet() and compare with budgetLimits\n"
        );
        codeInput.setPrefHeight(350);
        codeInput.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 13px;");
        
        // Buttons
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        
        Button submitBtn = new Button("Calculate Budget");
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
                feedbackLabel.setText("Please write some budget calculation code before submitting!");
                return;
            }
            
            try {
                AnswerCheckResponse response = apiClient.checkAnswer("budget_calculator_task", code);
                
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
                    alert.setHeaderText("Budget Calculator Complete!");
                    alert.setContentText("You've successfully helped John track his expenses!\n" +
                        "Now he knows exactly how much he's spending in each category.\n" +
                        (response.pointsEarned > 0 ? "+100 points earned!" : "Already completed - no extra points."));
                    alert.showAndWait();
                    
                } else {
                    feedbackLabel.setStyle("-fx-text-fill: #d35400;");
                    String message = response.feedback + "\n\n";
                    
                    for (String detail : response.detailedFeedback) {
                        message += detail + "\n";
                    }
                    
                    message += "\nTry again! Remember to use HashMap methods: get(), put(), keySet()!";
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
            alert.setHeaderText("Need help with HashMap budget calculation?");
            alert.setContentText(
                "This task teaches you to use HashMaps for data aggregation!\n\n" +
                "REQUIRED HashMap methods:\n" +
                "- .put(key, value) - Store or update a value\n" +
                "- .get(key) - Retrieve a value\n" +
                "- .keySet() - Get all keys for iteration\n\n" +
                "DO NOT:\n" +
                "- Use separate variables (foodTotal, transportTotal, etc.)\n" +
                "- Hardcode total amounts\n" +
                "- Use stream operations\n\n" +
                "DO:\n" +
                "1. Create categoryTotals HashMap with all categories set to 0.0\n" +
                "2. Use for (Expense expense : expenses) to loop\n" +
                "3. Use categoryTotals.get() and .put() to update totals\n" +
                "4. Use for (String category : categoryTotals.keySet()) to compare budgets\n" +
                "5. Use budgetLimits.get(category) to get each budget limit"
            );
            alert.showAndWait();
        });

        exampleBtn.setOnAction(e -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Example Code Structure");
            alert.setHeaderText("Here's how to use HashMaps for budget calculation:");
            alert.setContentText(
                "// Step 1: Create HashMap with initial values\n" +
                "HashMap<String, Double> categoryTotals = new HashMap<>();\n" +
                "categoryTotals.put(\"food\", 0.0);\n" +
                "categoryTotals.put(\"transport\", 0.0);\n" +
                "// ... add other categories\n\n" +
                "// Step 2: Loop through expenses and update totals\n" +
                "for (Expense expense : expenses) {\n" +
                "    String cat = expense.category;\n" +
                "    double current = categoryTotals.get(cat);\n" +
                "    categoryTotals.put(cat, current + expense.amount);\n" +
                "}\n\n" +
                "// Step 3: Compare with budgets using keySet()\n" +
                "for (String category : categoryTotals.keySet()) {\n" +
                "    double spent = categoryTotals.get(category);\n" +
                "    double budget = budgetLimits.get(category);\n" +
                "    if (spent <= budget) { /* within budget */ }\n" +
                "}\n\n" +
                "Complete the code with all 4 categories!"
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
            expenseLabel,
            predefinedExpenses,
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