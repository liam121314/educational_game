import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;

public class TreeTraversalTaskScreen {
    private Stage stage;
    private User currentUser;
    private APIClient apiClient;
    private LoginApp loginApp;

    public TreeTraversalTaskScreen(Stage stage, User currentUser, APIClient apiClient, LoginApp loginApp) {
        this.stage = stage;
        this.currentUser = currentUser;
        this.apiClient = apiClient;
        this.loginApp = loginApp;
    }

    public Scene createTreeTraversalTaskScene() {
        VBox mainLayout = new VBox(15);
        mainLayout.setAlignment(Pos.TOP_CENTER);
        mainLayout.setPadding(new Insets(20));
        mainLayout.setStyle("-fx-background-color: #f8f9fa;");

        // Story title
        Label storyTitle = new Label("Chapter 4: The Course Prerequisite Checker");
        storyTitle.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        storyTitle.setStyle("-fx-text-fill: #2c3e50;");

        // Story text
        TextArea storyText = new TextArea(
            "John is excited about his upcoming semester! He wants to take MATH301 (Advanced Calculus), " +
            "but the university has a strict prerequisite system.\n\n" +
            "\"I need to check if I've completed all the prerequisites,\" John explains. " +
            "\"The math department organizes courses in a tree structure - each course has prerequisite courses " +
            "that must be completed first.\"\n\n" +
            "John shows you his transcript:\n" +
            "  Completed: MATH101 (Calculus I), MATH102 (Algebra), MATH103 (Vectors)\n" +
            "  NOT Completed: MATH104 (Matrices)\n\n" +
            "\"Can you help me figure out the correct order to take courses and check if I can take MATH301?\""
        );
        storyText.setWrapText(true);
        storyText.setEditable(false);
        storyText.setPrefHeight(180);
        storyText.setStyle("-fx-font-size: 13px; -fx-background-color: #e8f4fd;");

        // Task instruction
        Label taskLabel = new Label("Your Task: Implement Post-Order Tree Traversal to find course order");
        taskLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        taskLabel.setStyle("-fx-text-fill: #2c3e50;");

        // Tree diagram
        Label treeLabel = new Label("Prerequisite Tree Structure:");
        treeLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        treeLabel.setStyle("-fx-text-fill: #27ae60;");

        Pane treePane = createTreeDiagram();
        treePane.setPrefHeight(200);
        treePane.setStyle("-fx-background-color: #ffffff; -fx-border-color: #27ae60; -fx-border-radius: 5;");

        // What's provided vs what to implement
        Label providedLabel = new Label("PROVIDED FOR YOU (do not recreate):");
        providedLabel.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        providedLabel.setStyle("-fx-text-fill: #27ae60;");

        TextArea predefinedData = new TextArea(
            "// TreeNode class (already defined):\n" +
            "class TreeNode {\n" +
            "    String course;       // e.g., \"MATH301\"\n" +
            "    String name;         // e.g., \"Advanced Calculus\"\n" +
            "    TreeNode left;       // Left child (prerequisite)\n" +
            "    TreeNode right;      // Right child (prerequisite)\n" +
            "    TreeNode(String course, String name) { ... }\n" +
            "}\n\n" +
            "// Static variables (accessible from your methods):\n" +
            "static List<String> completedCourses = [\"MATH101\", \"MATH102\", \"MATH103\"];\n" +
            "static List<String> traversalResult = new ArrayList<>();  // Add courses here\n" +
            "static boolean canTakeMATH301 = true;   // Set to false if prereq missing\n" +
            "static String missingCourse = \"\";       // Set to missing course code\n\n" +
            "// IMPORTANT: MATH104 is NOT in completedCourses!"
        );
        predefinedData.setEditable(false);
        predefinedData.setPrefHeight(180);
        predefinedData.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 11px; -fx-background-color: #e8f5e8; -fx-border-color: #27ae60;");

        // What students must implement
        Label implementLabel = new Label("YOU MUST IMPLEMENT:");
        implementLabel.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        implementLabel.setStyle("-fx-text-fill: #e74c3c;");

        TextArea implementInfo = new TextArea(
            "1. CREATE all 7 TreeNode objects:\n" +
            "   TreeNode math101 = new TreeNode(\"MATH101\", \"Calculus I\");\n" +
            "   // ... create math102, math103, math104, math201, math202, math301\n\n" +
            "2. BUILD the tree by connecting nodes:\n" +
            "   math301.left = math201;  math301.right = math202;\n" +
            "   math201.left = math101;  math201.right = math102;\n" +
            "   math202.left = math103;  math202.right = math104;\n\n" +
            "3. WRITE a recursive void postOrder(TreeNode node) method:\n" +
            "   - Base case: if (node == null) return;\n" +
            "   - Recurse: postOrder(node.left); postOrder(node.right);\n" +
            "   - Add to result: traversalResult.add(node.course);\n" +
            "   - Check prereq: if (!completedCourses.contains(node.course)) ...\n\n" +
            "4. CALL your method: postOrder(math301);"
        );
        implementInfo.setEditable(false);
        implementInfo.setPrefHeight(180);
        implementInfo.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 11px; -fx-background-color: #ffeaa7; -fx-border-color: #e74c3c;");

        // Code input area
        Label codeLabel = new Label("Write your tree traversal code here:");
        codeLabel.setFont(Font.font("Arial", FontWeight.NORMAL, 14));

        TextArea codeInput = new TextArea();
        codeInput.setPromptText(
            "// ========== STEP 1: Create all TreeNode objects ==========\n" +
            "TreeNode math101 = new TreeNode(\"MATH101\", \"Calculus I\");\n" +
            "TreeNode math102 = new TreeNode(\"MATH102\", \"Algebra\");\n" +
            "// ... create math103, math104, math201, math202, math301\n\n" +
            "// ========== STEP 2: Connect nodes to build the tree ==========\n" +
            "math301.left = math201;\n" +
            "math301.right = math202;\n" +
            "// ... connect remaining nodes (see tree diagram above)\n\n" +
            "// ========== STEP 3: Write recursive post-order traversal ==========\n" +
            "// Define method: void postOrder(TreeNode node) { ... }\n" +
            "// Inside: check null, recurse left, recurse right, add to result\n\n" +
            "// ========== STEP 4: Call traversal and check prerequisites ==========\n" +
            "postOrder(math301);\n" +
            "// Check each course in traversalResult against completedCourses\n"
        );
        codeInput.setPrefHeight(350);
        codeInput.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 12px;");

        // Buttons
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);

        Button submitBtn = new Button("Check Prerequisites");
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
                feedbackLabel.setText("Please write your tree traversal code before submitting!");
                return;
            }

            try {
                AnswerCheckResponse response = apiClient.checkAnswer("tree_traversal_task", code);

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
                    alert.setHeaderText("Prerequisites Checked!");
                    alert.setContentText("You've successfully implemented tree traversal!\n" +
                        "John now knows he needs to complete MATH104 before taking MATH301.\n" +
                        (response.pointsEarned > 0 ? "+100 points earned!" : "Already completed - no extra points."));
                    alert.showAndWait();

                } else {
                    feedbackLabel.setStyle("-fx-text-fill: #d35400;");
                    String message = response.feedback + "\n\n";

                    for (String detail : response.detailedFeedback) {
                        message += detail + "\n";
                    }

                    message += "\nRemember: Post-order = Left -> Right -> Root (prerequisites first!)";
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
            alert.setHeaderText("Understanding the Tree Traversal Task");
            alert.setContentText(
                "KEY CONCEPTS:\n\n" +
                "1. TREE STRUCTURE:\n" +
                "   Each node has: course code, name, left child, right child\n" +
                "   Parent depends on BOTH children (prerequisites)\n\n" +
                "2. POST-ORDER TRAVERSAL:\n" +
                "   Process children BEFORE parent (prereqs before course)\n" +
                "   Order: Left subtree -> Right subtree -> Current node\n\n" +
                "3. RECURSION:\n" +
                "   - Base case: What if node is null? (return!)\n" +
                "   - Recursive case: Call function on left, then right\n" +
                "   - After recursion: Process current node\n\n" +
                "4. CHECKING PREREQUISITES:\n" +
                "   For each course (except MATH301), check:\n" +
                "   if (!completedCourses.contains(course)) {\n" +
                "       canTakeMATH301 = false;\n" +
                "       missingCourse = course;\n" +
                "   }\n\n" +
                "Think: Why must MATH104 come before MATH202 in the order?"
            );
            alert.showAndWait();
        });

        exampleBtn.setOnAction(e -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Example: Post-Order Traversal Concept");
            alert.setHeaderText("Understanding Post-Order Traversal:");
            alert.setContentText(
                "POST-ORDER means: Left subtree -> Right subtree -> Root\n\n" +
                "For a simple tree:     A\n" +
                "                      / \\\n" +
                "                     B   C\n\n" +
                "Post-order visits: B, C, A (children before parent)\n\n" +
                "WHY post-order for prerequisites?\n" +
                "Because you must complete prerequisites (children)\n" +
                "BEFORE you can take the course (parent)!\n\n" +
                "RECURSIVE PATTERN:\n" +
                "void postOrder(TreeNode node) {\n" +
                "    if (node == null) return;   // Base case\n" +
                "    postOrder(node.left);       // Process left child\n" +
                "    postOrder(node.right);      // Process right child\n" +
                "    // NOW process current node (add to result)\n" +
                "    traversalResult.add(node.course);\n" +
                "}\n\n" +
                "Now apply this to the MATH course tree!"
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
            treeLabel,
            treePane,
            new Separator(),
            providedLabel,
            predefinedData,
            implementLabel,
            implementInfo,
            new Separator(),
            codeLabel,
            codeInput,
            buttonBox,
            feedbackLabel
        );

        ScrollPane scrollPane = new ScrollPane(mainLayout);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #f8f9fa;");

        return new Scene(scrollPane, 1000, 1100);
    }

    private Pane createTreeDiagram() {
        Pane pane = new Pane();
        pane.setPrefSize(900, 200);

        // Tree layout coordinates
        // Level 0 (root): MATH301
        double rootX = 450, rootY = 30;

        // Level 1: MATH201, MATH202
        double l1LeftX = 250, l1RightX = 650, l1Y = 90;

        // Level 2: MATH101, MATH102, MATH103, MATH104
        double l2X1 = 150, l2X2 = 350, l2X3 = 550, l2X4 = 750, l2Y = 160;

        // Draw edges first (so they appear behind nodes)
        // Root to Level 1
        Line line1 = new Line(rootX, rootY + 15, l1LeftX, l1Y - 15);
        Line line2 = new Line(rootX, rootY + 15, l1RightX, l1Y - 15);

        // Level 1 to Level 2
        Line line3 = new Line(l1LeftX, l1Y + 15, l2X1, l2Y - 15);
        Line line4 = new Line(l1LeftX, l1Y + 15, l2X2, l2Y - 15);
        Line line5 = new Line(l1RightX, l1Y + 15, l2X3, l2Y - 15);
        Line line6 = new Line(l1RightX, l1Y + 15, l2X4, l2Y - 15);

        line1.setStroke(Color.GRAY);
        line2.setStroke(Color.GRAY);
        line3.setStroke(Color.GRAY);
        line4.setStroke(Color.GRAY);
        line5.setStroke(Color.GRAY);
        line6.setStroke(Color.GRAY);

        pane.getChildren().addAll(line1, line2, line3, line4, line5, line6);

        // Draw nodes
        // Root node (target course)
        createNode(pane, rootX, rootY, "MATH301", "Advanced Calculus", Color.web("#e74c3c"), Color.WHITE);

        // Level 1 nodes
        createNode(pane, l1LeftX, l1Y, "MATH201", "Calculus II", Color.web("#3498db"), Color.WHITE);
        createNode(pane, l1RightX, l1Y, "MATH202", "Linear Algebra", Color.web("#3498db"), Color.WHITE);

        // Level 2 nodes (completed = green, not completed = orange)
        createNode(pane, l2X1, l2Y, "MATH101", "Calculus I", Color.web("#27ae60"), Color.WHITE); // Completed
        createNode(pane, l2X2, l2Y, "MATH102", "Algebra", Color.web("#27ae60"), Color.WHITE);    // Completed
        createNode(pane, l2X3, l2Y, "MATH103", "Vectors", Color.web("#27ae60"), Color.WHITE);   // Completed
        createNode(pane, l2X4, l2Y, "MATH104", "Matrices", Color.web("#e67e22"), Color.WHITE);  // NOT Completed

        // Legend
        Text legend = new Text(20, 190, "Legend:  ");
        legend.setFont(Font.font("Arial", FontWeight.BOLD, 11));

        Circle greenDot = new Circle(80, 186, 6, Color.web("#27ae60"));
        Text greenText = new Text(90, 190, "Completed  ");
        greenText.setFont(Font.font("Arial", 11));

        Circle orangeDot = new Circle(175, 186, 6, Color.web("#e67e22"));
        Text orangeText = new Text(185, 190, "NOT Completed  ");
        orangeText.setFont(Font.font("Arial", 11));

        Circle redDot = new Circle(290, 186, 6, Color.web("#e74c3c"));
        Text redText = new Text(300, 190, "Target Course");
        redText.setFont(Font.font("Arial", 11));

        pane.getChildren().addAll(legend, greenDot, greenText, orangeDot, orangeText, redDot, redText);

        return pane;
    }

    private void createNode(Pane pane, double x, double y, String code, String name, Color fillColor, Color textColor) {
        // Create rounded rectangle effect using a larger circle
        Circle circle = new Circle(x, y, 30);
        circle.setFill(fillColor);
        circle.setStroke(Color.DARKGRAY);
        circle.setStrokeWidth(2);

        // Course code text
        Text codeText = new Text(x - 25, y - 3, code);
        codeText.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        codeText.setFill(textColor);

        // Course name text (smaller, below)
        Text nameText = new Text(x - 35, y + 12, name);
        nameText.setFont(Font.font("Arial", 8));
        nameText.setFill(textColor);

        pane.getChildren().addAll(circle, codeText, nameText);
    }
}
