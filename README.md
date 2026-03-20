# Code Battle Arena

A gamified educational platform for learning data structures and algorithms through story-driven tasks and real-time competitive coding battles.

## Overview

Code Battle Arena is a desktop application that makes learning data structures and algorithms (DSA) engaging through two modes:

- **Story Mode** — Four narrative chapters where you help a character named John solve real-world problems that map to core DSA concepts
- **Competition Mode** — Live 1v1 coding battles against other players in real time

A points and levelling system rewards your progress across both modes, and a public leaderboard tracks the top players.

## Features

### Story Mode (Single Player)

| Chapter | Story | Concept Taught |
|---------|-------|----------------|
| Chapter 1: The Grocery Trip | Sort John's grocery receipt by price | Bubble Sort |
| Chapter 2: Budget Calculator | Track John's spending by category | HashMaps |
| Chapter 3: The Lost Coursework | Find a student record in a database | Binary Search |
| Chapter 4: Course Prerequisites | Resolve course dependencies in order | Tree Traversal (Post-order) |

Each chapter provides:
- A narrative context explaining *why* you need the algorithm
- Pre-loaded data structures (you write only the logic)
- A code editor with hints available
- Instant feedback with detailed explanations

### Competition Mode (Multiplayer)

- Queue up and get matched against another player in real time
- Both players receive the **same randomly generated problem**
- Write and submit Java code — first correct answer wins
- Chat with your opponent during the match
- Problems include: sorting, binary search, and array counting challenges

### Gamification

- **Points**: Earn 100 points per chapter (first completion) and 25 points per competition win
- **Levels**: Your level = floor(totalPoints / 200) + 1
- **Streaks**: Compete daily to build a consecutive-day streak (+1 bonus point per day)
- **Leaderboard**: See the top 10 players ranked by points

## Prerequisites

Before running the application, make sure you have the following installed:

- **Java 17** or later — [Download](https://adoptium.net/)
- **JavaFX 21** — included via Maven dependencies
- **Maven** — [Download](https://maven.apache.org/download.cgi)
- **Node.js 18+** — [Download](https://nodejs.org/)
- **MongoDB** — [Download](https://www.mongodb.com/try/download/community) (must be running locally on port 27017)

## Getting Started

### 1. Start MongoDB

Make sure MongoDB is running locally on the default port:

```bash
mongod
```

Or if using Homebrew on macOS:

```bash
brew services start mongodb-community
```

### 2. Start the Backend Server

```bash
cd back-end
npm install
npm start
```

The server will start on `http://localhost:3000`. You should see:

```
MongoDB connected successfully
TestRunner compiled successfully
Server running on port 3000
```

### 3. Start the Frontend Client

In a new terminal:

```bash
cd front-end
mvn javafx:run
```

This will launch the JavaFX desktop application.

## How to Play

### Getting Started

1. **Register** a new account with a username, email, and password (minimum 6 characters)
2. **Log in** to reach the Game Hub

### Story Mode

1. Select a chapter from the Game Hub
2. Read the story to understand the problem context
3. Review the **pre-loaded data structures** shown on screen — these are provided for you
4. Write your Java sorting/search/traversal logic in the code editor
5. Click **Submit Answer** to have your code compiled and evaluated on the server
6. Check the detailed feedback to see what passed and what needs fixing
7. Use the **Get Hint** button if you need guidance

**Important rules:**
- Do NOT recreate or modify the pre-loaded data structures
- Do NOT use built-in sort methods (e.g., `Collections.sort`, `Arrays.sort`)
- Write only the algorithm logic — the surrounding code is handled for you

### Competition Mode

1. Click **LIVE COMPETITION** from the Game Hub
2. Wait in the matchmaking queue for an opponent
3. When matched, read the challenge and write your solution
4. Click **Submit Answer** — if incorrect, you can revise and resubmit
5. First correct answer wins! The winner earns 25 points
6. Use the chat panel to communicate with your opponent

### Leaderboard

Click **Leaderboard** from the Game Hub to see the top 10 players ranked by total points, showing their level and competition wins.

## Project Structure

```
educational_game/
├── back-end/
│   ├── server.js          # Express server, API routes, Socket.IO, code execution
│   ├── TestRunner.java    # Java reflection harness for executing user code
│   ├── package.json       # Node.js dependencies
│   └── temp/              # Temporary directory for code compilation (auto-created)
│
└── front-end/
    ├── pom.xml            # Maven build configuration
    └── src/main/java/
        ├── LoginApp.java              # Entry point, login/register, game hub
        ├── APIClient.java             # HTTP client for backend communication
        ├── TaskScreen.java            # Chapter 1: Grocery Sorting
        ├── BudgetTaskScreen.java      # Chapter 2: Budget Calculator
        ├── BinarySearchTaskScreen.java # Chapter 3: Binary Search
        ├── TreeTraversalTaskScreen.java # Chapter 4: Tree Traversal
        ├── CompetitionScreen.java     # Competition mode UI
        └── CompetitionClient.java     # Socket.IO client for real-time events
```

## Tech Stack

| Component | Technology |
|-----------|------------|
| Frontend | Java 17, JavaFX 21 |
| Backend | Node.js, Express 4 |
| Database | MongoDB (Mongoose) |
| Real-time | Socket.IO 4 |
| Auth | JWT (jsonwebtoken), bcryptjs |
| Build | Maven (frontend), npm (backend) |
| Code Execution | Java Reflection (TestRunner) |

## Troubleshooting

| Problem | Solution |
|---------|----------|
| "Cannot connect to server" | Make sure the backend is running on port 3000 |
| "MongoDB connection error" | Ensure MongoDB is running on localhost:27017 |
| "TestRunner compilation failed" | Check that `javac` is available in your PATH (Java 17+) |
| Competition not matching | You need two players in the queue — open two client instances |
| Code submission timeout | Check your code for infinite loops; execution timeout is 5–10 seconds |

## Author

**Shinyoung Jo** — University of St Andrews, School of Computer Science

Supervisor: Ruth Letham

CS4099 Honours Project, 2025–2026
