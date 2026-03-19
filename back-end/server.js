const express = require('express');
const http = require('http');
const socketIO = require('socket.io');
const mongoose = require('mongoose');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const cors = require('cors');
const { execSync } = require('child_process');
const fs = require('fs');
const path = require('path');
require('dotenv').config();

const app = express();
const server = http.createServer(app);

// initialize Socket.IO for competition
const io = socketIO(server, {
  cors: {
    origin: "*",
    methods: ["GET", "POST"]
  }
});

const PORT = process.env.PORT || 3000;

// Middleware
app.use(cors());
app.use(express.json());

// MongoDB Connection
mongoose.connect(process.env.MONGODB_URI || 'mongodb://localhost:27017/educational_game', {
  useNewUrlParser: true,
  useUnifiedTopology: true
})
.then(() => console.log('MongoDB connected successfully'))
.catch(err => console.error('MongoDB connection error:', err));

// User Schema
const userSchema = new mongoose.Schema({
  username: { type: String, required: true, unique: true },
  email: { type: String, required: true, unique: true },
  passwordHash: { type: String, required: true },
  totalPoints: { type: Number, default: 0 },
  currentLevel: { type: Number, default: 1 },
  competitionStreak: { type: Number, default: 0 },   // consecutive days with a competition
  lastCompetitionDate: { type: Date, default: null }, // last date user participated in competition
  competitionWins: { type: Number, default: 0 },
  competitionLosses: { type: Number, default: 0 },
  completedTasks: [String],
  createdAt: { type: Date, default: Date.now },
  lastLogin: Date
});

const User = mongoose.model('User', userSchema);

// JWT Secret
const JWT_SECRET = process.env.JWT_SECRET || 'change_this_secret_key';

// Middleware to verify JWT
const authenticateToken = (req, res, next) => {
  const authHeader = req.headers['authorization'];
  const token = authHeader && authHeader.split(' ')[1];

  if (!token) {
    return res.status(401).json({ error: 'Access token required' });
  }

  jwt.verify(token, JWT_SECRET, (err, user) => {
    if (err) {
      return res.status(403).json({ error: 'Invalid or expired token' });
    }
    req.user = user;
    next();
  });
};

// ============ COMPETITION SYSTEM (Socket.IO) ============

// In-memory storage for active competitions
const competitions = new Map();
const waitingPlayers = [];

// ============================================================
// COMPETITION QUESTION GENERATORS
// ============================================================

const GROCERY_POOL = [
  'Milk', 'Bread', 'Eggs', 'Cheese', 'Apples', 'Butter', 'Yogurt', 'Juice',
  'Coffee', 'Tea', 'Rice', 'Pasta', 'Cereal', 'Chicken', 'Salmon',
  'Carrots', 'Tomatoes', 'Onions', 'Potatoes', 'Biscuits'
];

function generateSortingQuestion() {
  const shuffled = [...GROCERY_POOL].sort(() => Math.random() - 0.5);
  const items = shuffled.slice(0, 5).map(name => ({
    name,
    price: parseFloat((Math.random() * 9 + 1).toFixed(2))
  }));
  const sorted = [...items].sort((a, b) => b.price - a.price);
  return { type: 'sorting', items, expectedOrder: sorted.map(i => i.name) };
}

function generateBinarySearchQuestion() {
  const n = 16;
  const start = Math.floor(Math.random() * 100) + 10;
  const step = Math.floor(Math.random() * 5) + 2;
  const array = Array.from({ length: n }, (_, i) => start + i * step);
  const targetIndex = Math.floor(Math.random() * n);
  return { type: 'binary_search', array, target: array[targetIndex], expectedIndex: targetIndex };
}

function generateArrayCountQuestion() {
  const n = Math.floor(Math.random() * 5) + 8; // 8-12 elements
  const array = Array.from({ length: n }, () => Math.floor(Math.random() * 50) + 1);
  const threshold = Math.floor(Math.random() * 20) + 10; // 10-29
  const expectedCount = array.filter(x => x > threshold).length;
  return { type: 'array_count', array, threshold, expectedCount };
}

function generateCompetitionQuestion() {
  const types = ['sorting', 'binary_search', 'array_count'];
  const type = types[Math.floor(Math.random() * types.length)];
  if (type === 'sorting') return generateSortingQuestion();
  if (type === 'binary_search') return generateBinarySearchQuestion();
  return generateArrayCountQuestion();
}

function formatQuestionForDisplay(question) {
  if (question.type === 'sorting') {
    const itemLines = question.items.map(i => `  - ${i.name}: $${i.price.toFixed(2)}`).join('\n');
    return {
      displayText:
        'CHALLENGE: Sort Grocery Items\n\n' +
        'Sort these items by price (HIGHEST to LOWEST):\n' +
        itemLines + '\n\n' +
        'Rules:\n' +
        '  - Items list is pre-loaded (do NOT recreate it)\n' +
        '  - Use nested for loops (bubble sort)\n' +
        '  - No built-in sort methods!\n' +
        'First correct answer wins!',
      codeTemplate:
        '// Bubble sort: sort items by price, highest to lowest\n' +
        'for (int i = 0; i < items.size() - 1; i++) {\n' +
        '    for (int j = 0; j < items.size() - 1 - i; j++) {\n' +
        '        if (items.get(j).price < items.get(j + 1).price) {\n' +
        '            GroceryItem temp = items.get(j);\n' +
        '            items.set(j, items.get(j + 1));\n' +
        '            items.set(j + 1, temp);\n' +
        '        }\n' +
        '    }\n' +
        '}'
    };
  } else if (question.type === 'binary_search') {
    return {
      displayText:
        'CHALLENGE: Binary Search\n\n' +
        `Find the INDEX of target = ${question.target} in:\n` +
        `[${question.array.join(', ')}]\n\n` +
        'Rules:\n' +
        '  - Array is pre-loaded as: int[] numbers\n' +
        '  - Track steps: searchSteps++ inside loop\n' +
        '  - Store answer in: int result = -1;\n' +
        '  - No linear search allowed!\n' +
        'First correct answer wins!',
      codeTemplate:
        '// Binary search for target in numbers array\n' +
        'int left = 0;\n' +
        'int right = numbers.length - 1;\n' +
        'int result = -1;\n' +
        'while (left <= right) {\n' +
        '    searchSteps++;\n' +
        '    int mid = left + (right - left) / 2;\n' +
        '    if (numbers[mid] == target) {\n' +
        '        result = mid;\n' +
        '        break;\n' +
        '    } else if (numbers[mid] < target) {\n' +
        '        left = mid + 1;\n' +
        '    } else {\n' +
        '        right = mid - 1;\n' +
        '    }\n' +
        '}'
    };
  } else { // array_count
    return {
      displayText:
        'CHALLENGE: Array Counting\n\n' +
        `Count how many numbers are GREATER than ${question.threshold} in:\n` +
        `[${question.array.join(', ')}]\n\n` +
        'Rules:\n' +
        '  - Array is pre-loaded as: int[] numbers\n' +
        '  - Threshold is pre-loaded as: int threshold\n' +
        '  - Store your answer in: int count = 0;\n' +
        'First correct answer wins!',
      codeTemplate:
        '// Count elements greater than threshold\n' +
        'int count = 0;\n' +
        'for (int i = 0; i < numbers.length; i++) {\n' +
        '    if (numbers[i] > threshold) {\n' +
        '        count++;\n' +
        '    }\n' +
        '}'
    };
  }
}

class CompetitionRoom {
  constructor(roomId, player1, player2) {
    this.roomId = roomId;
    this.players = [
      { userId: player1.userId, username: player1.username, socketId: player1.socketId, submitted: false, correct: false },
      { userId: player2.userId, username: player2.username, socketId: player2.socketId, submitted: false, correct: false }
    ];
    this.status = 'active';
    this.winner = null;
    this.question = generateCompetitionQuestion();
    this.startTime = Date.now();
  }
}

// Helper function to parse Socket.IO data safely
function parseSocketData(data) {
  if (typeof data === 'string') {
    try {
      return JSON.parse(data);
    } catch (e) {
      console.error('Failed to parse socket data:', data);
      return null;
    }
  }
  return data;
}

// Socket.IO connection handler
io.on('connection', (socket) => {
  console.log('User connected to competition system:', socket.id);

  socket.on('join-competition', async (data) => {
    try {
      const parsedData = parseSocketData(data);
      if (!parsedData || !parsedData.token) {
        socket.emit('error', { message: 'Invalid data or missing token' });
        return;
      }

      const decoded = jwt.verify(parsedData.token, JWT_SECRET);
      const user = await User.findById(decoded.userId);
      
      if (!user) {
        socket.emit('error', { message: 'User not found' });
        return;
      }

      const player = {
        userId: user._id.toString(),
        username: user.username,
        socketId: socket.id
      };

      // Check if already waiting
      const alreadyWaiting = waitingPlayers.find(p => p.userId === player.userId);
      if (alreadyWaiting) {
        socket.emit('error', { message: 'Already in queue' });
        return;
      }

      waitingPlayers.push(player);
      socket.emit('queue-joined', { message: 'Looking for opponent...' });

      // Try to match players
      if (waitingPlayers.length >= 2) {
        const player1 = waitingPlayers.shift();
        const player2 = waitingPlayers.shift();

        const roomId = `room_${Date.now()}`;
        const room = new CompetitionRoom(roomId, player1, player2);
        competitions.set(roomId, room);

        // Format question for display
        const { displayText, codeTemplate } = formatQuestionForDisplay(room.question);

        // Award daily participation point (+1) to each player if not already earned today
        const today = new Date();
        today.setHours(0, 0, 0, 0);

        for (const p of [player1, player2]) {
          const dbUser = await User.findById(p.userId);
          const lastComp = dbUser.lastCompetitionDate ? new Date(dbUser.lastCompetitionDate) : null;
          if (lastComp) lastComp.setHours(0, 0, 0, 0);

          const alreadyEarnedToday = lastComp && lastComp.getTime() === today.getTime();
          if (!alreadyEarnedToday) {
            const diffDays = lastComp ? Math.round((today - lastComp) / (1000 * 60 * 60 * 24)) : null;
            const newStreak = diffDays === 1 ? (dbUser.competitionStreak || 0) + 1 : 1;
            await User.findByIdAndUpdate(p.userId, {
              $inc: { totalPoints: 1 },
              $set: { lastCompetitionDate: today, competitionStreak: newStreak }
            });
          }
        }

        // Notify both players - same question for both
        io.to(player1.socketId).emit('match-found', {
          roomId,
          opponent: player2.username,
          displayText,
          codeTemplate,
          message: 'Match found! Start coding! (+1 daily participation point awarded)'
        });

        io.to(player2.socketId).emit('match-found', {
          roomId,
          opponent: player1.username,
          displayText,
          codeTemplate,
          message: 'Match found! Start coding! (+1 daily participation point awarded)'
        });

        console.log(`Competition match: ${player1.username} vs ${player2.username} | Question: ${room.question.type}`);
      }

    } catch (error) {
      console.error('Join competition error:', error);
      socket.emit('error', { message: 'Authentication failed' });
    }
  });

  socket.on('submit-competition-answer', async (data) => {
    try {
      const parsedData = parseSocketData(data);
      if (!parsedData) {
        socket.emit('error', { message: 'Invalid data format' });
        return;
      }

      const { roomId, code, token } = parsedData;
      const decoded = jwt.verify(token, JWT_SECRET);
      const room = competitions.get(roomId);

      if (!room || room.status !== 'active') {
        socket.emit('error', { message: 'Competition not active' });
        return;
      }

      const player = room.players.find(p => p.userId === decoded.userId);
      if (!player) {
        socket.emit('error', { message: 'Player not in this room' });
        return;
      }

      // Check answer with anti-cheating measures (dispatch to question-specific validator)
      const result = await checkCompetitionAnswer(code, room.question);
      
      player.submitted = true;
      player.correct = result.correct;

      // Notify both players about submission
      room.players.forEach(p => {
        io.to(p.socketId).emit('player-submitted', {
          username: player.username,
          isYou: p.userId === player.userId
        });
      });

      // Send result to submitter
      socket.emit('answer-result', {
        correct: result.correct,
        feedback: result.feedback,
        detailedFeedback: result.detailedFeedback
      });

      // Check if someone won
      if (result.correct) {
        room.status = 'finished';
        room.winner = player.userId;

        const loser = room.players.find(p => p.userId !== player.userId);

        // Update database: winner gets +25 points, loser gets nothing extra
        const updatedWinner = await User.findByIdAndUpdate(
          player.userId,
          { $inc: { competitionWins: 1, totalPoints: 25 } },
          { new: true }
        );

        const updatedLoser = await User.findByIdAndUpdate(
          loser.userId,
          { $inc: { competitionLosses: 1 } },
          { new: true }
        );

        // Notify both players with their updated point totals
        for (const p of room.players) {
          const isWinner = p.userId === player.userId;
          const updatedUser = isWinner ? updatedWinner : updatedLoser;
          io.to(p.socketId).emit('competition-ended', {
            winner: player.username,
            winnerId: player.userId,
            isWinner,
            newTotalPoints: updatedUser ? updatedUser.totalPoints : null,
            message: isWinner ? 'You won! +25 points!' : `${player.username} won!`
          });
        }

        // Clean up room
        setTimeout(() => competitions.delete(roomId), 30000);
      }

    } catch (error) {
      console.error('Competition submission error:', error);
      socket.emit('error', { message: 'Submission failed' });
    }
  });

  // ---- Chat message handler ----
  socket.on('chat-message', (data) => {
    try {
      const parsedData = parseSocketData(data);
      if (!parsedData) return;

      const { roomId, message, username } = parsedData;
      if (!roomId || !message || !username) return;

      const room = competitions.get(roomId);
      if (!room || room.status !== 'active') return;

      // Broadcast to both players in the room
      room.players.forEach(p => {
        io.to(p.socketId).emit('chat-message', {
          username,
          message: message.substring(0, 300), // cap message length
          timestamp: Date.now()
        });
      });
    } catch (error) {
      console.error('Chat message error:', error);
    }
  });

  socket.on('leave-competition', (data) => {
    try {
      const parsedData = parseSocketData(data);
      const roomId = parsedData ? parsedData.roomId : null;
      
      // Remove from waiting queue
      const waitingIndex = waitingPlayers.findIndex(p => p.socketId === socket.id);
      if (waitingIndex !== -1) {
        waitingPlayers.splice(waitingIndex, 1);
      }

      // Handle active competition
      if (roomId) {
        const room = competitions.get(roomId);
        if (room && room.status === 'active') {
          const leavingPlayer = room.players.find(p => p.socketId === socket.id);
          const opponent = room.players.find(p => p.socketId !== socket.id);

          if (leavingPlayer && opponent) {
            room.status = 'finished';
            
            // Award win to remaining player and send updated points
            User.findByIdAndUpdate(opponent.userId,
              { $inc: { competitionWins: 1, totalPoints: 25 } },
              { new: true }
            ).then(updatedUser => {
              io.to(opponent.socketId).emit('opponent-left', {
                message: `${leavingPlayer.username} left. You win! +25 points!`,
                newTotalPoints: updatedUser ? updatedUser.totalPoints : null
              });
            }).catch(() => {
              io.to(opponent.socketId).emit('opponent-left', {
                message: `${leavingPlayer.username} left. You win! +25 points!`
              });
            });
            
            setTimeout(() => competitions.delete(roomId), 5000);
          }
        }
      }
    } catch (error) {
      console.error('Leave competition error:', error);
    }
  });

  socket.on('disconnect', () => {
    console.log('User disconnected from competition:', socket.id);
    
    // Remove from waiting queue
    const waitingIndex = waitingPlayers.findIndex(p => p.socketId === socket.id);
    if (waitingIndex !== -1) {
      waitingPlayers.splice(waitingIndex, 1);
    }

    // Handle active competitions
    for (const [roomId, room] of competitions.entries()) {
      if (room.status === 'active') {
        const disconnectedPlayer = room.players.find(p => p.socketId === socket.id);
        const opponent = room.players.find(p => p.socketId !== socket.id);

        if (disconnectedPlayer && opponent) {
          room.status = 'finished';
          
          // Award win to remaining player and send updated points
          User.findByIdAndUpdate(opponent.userId,
            { $inc: { competitionWins: 1, totalPoints: 25 } },
            { new: true }
          ).then(updatedUser => {
            io.to(opponent.socketId).emit('opponent-left', {
              message: `${disconnectedPlayer.username} disconnected. You win! +25 points!`,
              newTotalPoints: updatedUser ? updatedUser.totalPoints : null
            });
          }).catch(() => {
            io.to(opponent.socketId).emit('opponent-left', {
              message: `${disconnectedPlayer.username} disconnected. You win! +25 points!`
            });
          });
          
          setTimeout(() => competitions.delete(roomId), 5000);
          break;
        }
      }
    }
  });
});

// ============ AUTHENTICATION ROUTES ============

// Register
app.post('/api/register', async (req, res) => {
  try {
    const { username, email, password } = req.body;

    if (!username || !email || !password) {
      return res.status(400).json({ error: 'All fields are required' });
    }

    if (password.length < 6) {
      return res.status(400).json({ error: 'Password must be at least 6 characters' });
    }

    // Check existing user
    const existingUser = await User.findOne({ $or: [{ username }, { email }] });
    if (existingUser) {
      return res.status(400).json({ error: 'Username or email already exists' });
    }

    // Hash password
    const passwordHash = await bcrypt.hash(password, 10);

    // Create user
    const newUser = new User({
      username,
      email,
      passwordHash
    });

    await newUser.save();

    // Generate token
    const token = jwt.sign(
      { userId: newUser._id, username: newUser.username },
      JWT_SECRET,
      { expiresIn: '24h' }
    );

    res.status(201).json({
      message: 'Registration successful',
      token,
      user: {
        id: newUser._id,
        username: newUser.username,
        email: newUser.email,
        totalPoints: 0,
        currentLevel: 1,
        competitionStreak: 0,
        completedTasks: newUser.completedTasks || []
      }
    });

  } catch (error) {
    console.error('Registration error:', error);
    res.status(500).json({ error: 'Server error during registration' });
  }
});

// Login
app.post('/api/login', async (req, res) => {
  try {
    const { username, password } = req.body;

    if (!username || !password) {
      return res.status(400).json({ error: 'Username and password required' });
    }

    // Find user
    const user = await User.findOne({ 
      $or: [{ username }, { email: username }] 
    });

    if (!user) {
      return res.status(401).json({ error: 'Invalid credentials' });
    }

    // Verify password
    const validPassword = await bcrypt.compare(password, user.passwordHash);
    if (!validPassword) {
      return res.status(401).json({ error: 'Invalid credentials' });
    }

    // Update last login only - no points awarded for just logging in
    user.lastLogin = new Date();
    await user.save();

    // Generate token
    const token = jwt.sign(
      { userId: user._id, username: user.username },
      JWT_SECRET,
      { expiresIn: '24h' }
    );

    res.json({
      message: 'Login successful',
      token,
      user: {
        id: user._id,
        username: user.username,
        email: user.email,
        totalPoints: user.totalPoints || 0,
        currentLevel: user.currentLevel,
        competitionStreak: user.competitionStreak || 0,
        completedTasks: user.completedTasks
      }
    });

  } catch (error) {
    console.error('Login error:', error);
    res.status(500).json({ error: 'Server error during login' });
  }
});

// ============ PROTECTED ROUTES ============

// Get user profile
app.get('/api/profile', authenticateToken, async (req, res) => {
  try {
    const user = await User.findById(req.user.userId).select('-passwordHash');
    
    if (!user) {
      return res.status(404).json({ error: 'User not found' });
    }

    res.json({ user });

  } catch (error) {
    console.error('Profile error:', error);
    res.status(500).json({ error: 'Server error' });
  }
});

// Mark task as completed
app.post('/api/tasks/complete', authenticateToken, async (req, res) => {
  try {
    const { taskId } = req.body;

    const user = await User.findById(req.user.userId);
    if (!user) {
      return res.status(404).json({ error: 'User not found' });
    }

    if (!user.completedTasks.includes(taskId)) {
      user.completedTasks.push(taskId);
      await user.save();
    }

    res.json({
      message: 'Task marked as completed',
      completedTasks: user.completedTasks
    });

  } catch (error) {
    console.error('Task completion error:', error);
    res.status(500).json({ error: 'Server error' });
  }
});

// Get leaderboard
app.get('/api/leaderboard', async (req, res) => {
  try {
    const topUsers = await User.find()
      .select('username totalPoints currentLevel competitionStreak competitionWins')
      .sort({ totalPoints: -1, currentLevel: -1 })
      .limit(10);

    const leaderboard = topUsers.map(user => ({
      username: user.username,
      totalPoints: user.totalPoints || 0,
      currentLevel: user.currentLevel,
      competitionStreak: user.competitionStreak || 0,
      competitionWins: user.competitionWins || 0
    }));

    res.json({ leaderboard });

  } catch (error) {
    console.error('Leaderboard error:', error);
    res.status(500).json({ error: 'Server error' });
  }
});

// ============ TASK ANSWER CHECKING ============

// Initialize TestRunner 
const initializeTestRunner = () => {
  const testRunnerPath = path.join(__dirname, 'TestRunner.java');
  try {
    if (fs.existsSync(testRunnerPath)) {
      execSync(`javac "${testRunnerPath}"`, { cwd: __dirname });
      console.log('TestRunner compiled successfully');
    } else {
      console.error('WARNING: TestRunner.java not found!');
    }
  } catch (error) {
    console.error('Error compiling TestRunner:', error.message);
  }
};

// Compile TestRunner at startup
initializeTestRunner();

// Check task answer
app.post('/api/tasks/check-answer', authenticateToken, async (req, res) => {
  try {
    const { taskId, code } = req.body;

    if (!taskId || !code) {
      return res.status(400).json({ error: 'Task ID and code are required' });
    }

    // Task-specific validation logic
    let result = { correct: false, feedback: '', detailedFeedback: [] };

    if (taskId === 'grocery_sorting_task') {
      result = await checkGrocerySortingTask(code);
    } else if (taskId === 'budget_calculator_task') {
      result = await checkBudgetCalculatorTask(code);
    } else if (taskId === 'binary_search_task') {
      result = await checkBinarySearchTask(code);
    } else if (taskId === 'tree_traversal_task') {
      result = await checkTreeTraversalTask(code);
    } else {
      return res.status(400).json({ error: 'Unknown task ID' });
    }

    // If correct, mark task as complete and award points
    if (result.correct) {
      const user = await User.findById(req.user.userId);
      const isFirstCompletion = !user.completedTasks.includes(taskId);

      if (isFirstCompletion) {
        user.completedTasks.push(taskId);
        user.totalPoints = (user.totalPoints || 0) + 100;
        result.pointsEarned = 100;
      } else {
        result.pointsEarned = 0;
      }

      // Update level: 1 level per 200 points
      user.currentLevel = Math.max(1, Math.floor((user.totalPoints || 0) / 200) + 1);
      result.totalPoints = user.totalPoints || 0;

      await user.save();
    }

    res.json(result);

  } catch (error) {
    console.error('Answer checking error:', error);
    res.status(500).json({ error: 'Server error during answer checking' });
  }
});

// ============================================================
// COMPETITION ANSWER DISPATCHER + VALIDATORS
// ============================================================

async function checkCompetitionAnswer(code, question) {
  if (question.type === 'sorting')       return checkCompetitionSorting(code, question);
  if (question.type === 'binary_search') return checkCompetitionBinarySearch(code, question);
  if (question.type === 'array_count')   return checkCompetitionArrayCount(code, question);
  return { correct: false, feedback: 'Unknown question type', detailedFeedback: [] };
}

// --- Competition: Sorting (random items) ---
async function checkCompetitionSorting(code, question) {
  const feedback = [];
  let structureCorrect = true;

  // Anti-cheat: no built-in sort
  if (/(Collections\.sort|\.sort\(|Comparator|Arrays\.sort|\.sorted\()/i.test(code)) {
    feedback.push('✗ No built-in sort methods allowed!');
    structureCorrect = false;
  } else {
    feedback.push('✓ No built-in sort detected.');
  }

  // Nested loops required
  if (/for\s*\([^)]*\)[^{]*\{[\s\S]*?for\s*\(/i.test(code)) {
    feedback.push('✓ Nested for loops found.');
  } else {
    feedback.push('✗ Need nested for loops for bubble sort.');
    structureCorrect = false;
  }

  // Swap logic
  if (/(temp|swap|\.set\s*\()/i.test(code)) {
    feedback.push('✓ Swap logic found.');
  } else {
    feedback.push('✗ Missing swap logic.');
    structureCorrect = false;
  }

  // Price comparison
  if (/(\.price\s*[><]=?|[><]=?\s*.*\.price)/i.test(code)) {
    feedback.push('✓ Price comparison found.');
  } else {
    feedback.push('✗ Must compare .price fields.');
    structureCorrect = false;
  }

  // Block dangerous ops
  if (/(Runtime|ProcessBuilder|System\.exit|\.exec\(|Class\.forName|reflect|FileWriter|FileReader)/i.test(code)) {
    feedback.push('✗ SECURITY VIOLATION: dangerous operation blocked.');
    structureCorrect = false;
  }

  // Block items.add / items.clear
  if (/(items\s*=\s*new|items\.clear|items\.remove|items\.add)/i.test(code)) {
    feedback.push('✗ Cannot recreate or modify the predefined items list!');
    structureCorrect = false;
  }

  // Dynamic execution
  let outputCorrect = false;
  try {
    const execResult = await executeCompetitionSorting(code, question.items);
    if (execResult.success) {
      feedback.push('✓ Code runs and produces sorted output!');
      feedback.push(`   Sorted: ${execResult.output}`);
      outputCorrect = true;
    } else {
      feedback.push('✗ ' + execResult.error);
    }
  } catch (err) {
    feedback.push('✗ Execution error: ' + err.message);
  }

  const correct = structureCorrect && outputCorrect;
  return {
    correct,
    feedback: correct
      ? 'Correct! Items sorted perfectly!'
      : (outputCorrect && !structureCorrect ? 'Output OK but fix your structure (nested loops, no built-in sort).' : 'Not correct yet. Check your sorting logic.'),
    detailedFeedback: feedback
  };
}

async function executeCompetitionSorting(userCode, items) {
  const tempDir = path.join(__dirname, 'temp');
  const uniqueId = Date.now() + '_' + Math.random().toString(36).substr(2, 9);
  const className = `CompSort_${uniqueId}`;
  const filePath = path.join(tempDir, `${className}.java`);

  try {
    if (!fs.existsSync(tempDir)) fs.mkdirSync(tempDir, { recursive: true });

    const importPattern = /^\s*import\s+[\w.*]+\s*;/gm;
    const imports = userCode.match(importPattern) || [];
    let cleaned = userCode.replace(importPattern, '').trim()
      .replace(/items\.add\s*\([^)]*\)\s*;/gi, '')
      .replace(/new\s+GroceryItem\s*\([^)]*\)/gi, '')
      .replace(/List<GroceryItem>\s+items\s*=\s*new\s+ArrayList<>\(\)\s*;/gi, '')
      .replace(/ArrayList<GroceryItem>\s+items\s*=\s*new\s+ArrayList<>\(\)\s*;/gi, '')
      .replace(/class\s+GroceryItem\s*\{[\s\S]*?\}/gi, '')
      .replace(/items\s*=\s*new\s+ArrayList/gi, '// BLOCKED:')
      .replace(/items\.clear\s*\(\)/gi, '// BLOCKED:')
      .replace(/items\.remove/gi, '// BLOCKED:')
      .replace(/Runtime\s*\./gi, '// BLOCKED:')
      .replace(/System\.exit/gi, '// BLOCKED:')
      .replace(/ProcessBuilder/gi, '// BLOCKED:')
      .replace(/FileWriter|FileReader|BufferedWriter|PrintWriter/gi, '// BLOCKED:')
      .trim();

    // Generate predefined items from question data
    const itemsInit = items.map(i =>
      `        items.add(new GroceryItem("${i.name}", ${i.price}));`
    ).join('\n');

    const wrappedCode = `
${imports.join('\n')}
import java.util.*;

class GroceryItem {
    String name;
    double price;
    GroceryItem(String name, double price) { this.name = name; this.price = price; }
    @Override public String toString() { return name + ":" + price; }
}

public class ${className} {
    public static void run() {
        List<GroceryItem> items = new ArrayList<>();
${itemsInit}
        ${cleaned}
        System.out.println("SORTED:" + items.toString());
    }
}
`;
    fs.writeFileSync(filePath, wrappedCode);
    execSync(`javac "${filePath}"`, { cwd: tempDir, timeout: 5000 });

    const output = execSync(
      `java -cp "${__dirname}${path.delimiter}${tempDir}" TestRunner ${className}`,
      { timeout: 5000, encoding: 'utf8' }
    );

    // Check if sorted order is correct
    const sortedLine = output.split('\n').find(l => l.startsWith('SORTED:'));
    if (!sortedLine) return { success: false, error: 'No SORTED output found. Did you sort the items list?' };

    // Parse output names in order
    const itemsStr = sortedLine.replace('SORTED:[', '').replace(']', '');
    const outputNames = itemsStr.split(',').map(s => s.trim().split(':')[0]);

    // Check against expected order
    const expected = [...items].sort((a, b) => b.price - a.price).map(i => i.name);
    const isCorrect = outputNames.length === expected.length &&
      outputNames.every((name, idx) => name === expected[idx]);

    if (isCorrect) {
      return { success: true, output: sortedLine.replace('SORTED:', '') };
    } else {
      return { success: false, error: `Wrong order. Expected: [${expected.join(', ')}], Got: [${outputNames.join(', ')}]` };
    }
  } catch (err) {
    const msg = err.stderr ? err.stderr.toString() : err.message;
    return { success: false, error: 'Compilation/execution error: ' + msg.substring(0, 200) };
  } finally {
    try { if (fs.existsSync(filePath)) fs.unlinkSync(filePath); } catch (_) {}
    try {
      const classFile = path.join(tempDir, `${className}.class`);
      if (fs.existsSync(classFile)) fs.unlinkSync(classFile);
    } catch (_) {}
  }
}

// --- Competition: Binary Search (random array) ---
async function checkCompetitionBinarySearch(code, question) {
  const feedback = [];
  let structureCorrect = true;

  // Must not hardcode the answer
  const hardcodedResult = new RegExp(`result\\s*=\\s*${question.expectedIndex}\\s*;`);
  if (hardcodedResult.test(code)) {
    feedback.push('✗ ANTI-CHEAT: Hardcoded result detected!');
    structureCorrect = false;
  }

  // No linear search
  if (/for\s*\(\s*(int\s+)?\w+\s*=\s*0\s*;\s*\w+\s*<[^;]+;\s*\w+\s*\+\+\s*\)/i.test(code)) {
    feedback.push('✗ Linear search detected! Use binary search (while loop with left/right/mid).');
    structureCorrect = false;
  } else {
    feedback.push('✓ No linear search detected.');
  }

  // Must use while or for with mid
  if (/mid\s*=/.test(code) && /left|right/.test(code)) {
    feedback.push('✓ Binary search pattern (mid, left, right) found.');
  } else {
    feedback.push('✗ Missing binary search pattern (left, right, mid).');
    structureCorrect = false;
  }

  // Block dangerous ops
  if (/(Runtime|ProcessBuilder|System\.exit|\.exec\(|reflect|FileWriter|Arrays\.binarySearch|Collections\.binarySearch)/i.test(code)) {
    feedback.push('✗ SECURITY VIOLATION: blocked operation detected.');
    structureCorrect = false;
  }

  let outputCorrect = false;
  try {
    const execResult = await executeCompetitionBinarySearch(code, question);
    if (execResult.success) {
      feedback.push(`✓ Correct index found: ${execResult.resultIndex}`);
      feedback.push(`   Steps used: ${execResult.steps} (max allowed: ${Math.ceil(Math.log2(question.array.length)) + 1})`);
      outputCorrect = true;
    } else {
      feedback.push('✗ ' + execResult.error);
    }
  } catch (err) {
    feedback.push('✗ Execution error: ' + err.message);
  }

  const correct = structureCorrect && outputCorrect;
  return {
    correct,
    feedback: correct ? 'Correct! Binary search works perfectly!' : 'Not correct yet. Check your search logic.',
    detailedFeedback: feedback
  };
}

async function executeCompetitionBinarySearch(userCode, question) {
  const tempDir = path.join(__dirname, 'temp');
  const uniqueId = Date.now() + '_' + Math.random().toString(36).substr(2, 9);
  const className = `CompBSearch_${uniqueId}`;
  const filePath = path.join(tempDir, `${className}.java`);

  try {
    if (!fs.existsSync(tempDir)) fs.mkdirSync(tempDir, { recursive: true });

    const importPattern = /^\s*import\s+[\w.*]+\s*;/gm;
    const imports = userCode.match(importPattern) || [];
    let cleaned = userCode.replace(importPattern, '').trim()
      .replace(/int\s*\[\s*\]\s*numbers\s*=\s*\{[^}]*\}\s*;/gi, '')
      .replace(/int\s+target\s*=\s*\d+\s*;/gi, '')
      .replace(/int\s+(result)\s*=/gi, '$1 =')
      .replace(/int\s+(searchSteps)\s*=/gi, '$1 =')
      .replace(/int\s+(left)\s*=/gi, '$1 =')
      .replace(/int\s+(right)\s*=/gi, '$1 =')
      .replace(/Runtime\s*\./gi, '// BLOCKED:')
      .replace(/System\.exit/gi, '// BLOCKED:')
      .replace(/ProcessBuilder/gi, '// BLOCKED:')
      .replace(/Arrays\.binarySearch/gi, '// BLOCKED:')
      .replace(/FileWriter|FileReader|BufferedWriter|PrintWriter/gi, '// BLOCKED:')
      .trim();

    const arrayLiteral = `{${question.array.join(', ')}}`;
    const maxSteps = Math.ceil(Math.log2(question.array.length)) + 1;

    const wrappedCode = `
${imports.join('\n')}
import java.util.*;

public class ${className} {
    public static void run() {
        int[] numbers = ${arrayLiteral};
        int target = ${question.target};
        int result = -1;
        int searchSteps = 0;
        int left = 0;
        int right = numbers.length - 1;

        System.out.println("ARRAY_LENGTH:" + numbers.length);
        System.out.println("TARGET:" + target);

        // USER CODE
        ${cleaned}

        System.out.println("RESULT:" + result);
        System.out.println("STEPS:" + searchSteps);
    }
}
`;
    fs.writeFileSync(filePath, wrappedCode);
    execSync(`javac "${filePath}"`, { cwd: tempDir, timeout: 5000 });

    const output = execSync(
      `java -cp "${__dirname}${path.delimiter}${tempDir}" TestRunner ${className}`,
      { timeout: 5000, encoding: 'utf8' }
    );

    const resultLine = output.split('\n').find(l => l.startsWith('RESULT:'));
    const stepsLine  = output.split('\n').find(l => l.startsWith('STEPS:'));

    if (!resultLine) return { success: false, error: 'No RESULT output. Store your answer in: int result = -1;' };

    const resultIndex = parseInt(resultLine.replace('RESULT:', '').trim());
    const steps = stepsLine ? parseInt(stepsLine.replace('STEPS:', '').trim()) : 999;

    if (resultIndex !== question.expectedIndex) {
      return { success: false, error: `Wrong index. Expected ${question.expectedIndex}, got ${resultIndex}.` };
    }
    if (steps > maxSteps) {
      return { success: false, error: `Too many steps (${steps}). Max allowed: ${maxSteps}. Use binary search, not linear!` };
    }
    return { success: true, resultIndex, steps };

  } catch (err) {
    const msg = err.stderr ? err.stderr.toString() : err.message;
    return { success: false, error: 'Compilation/execution error: ' + msg.substring(0, 200) };
  } finally {
    try { if (fs.existsSync(filePath)) fs.unlinkSync(filePath); } catch (_) {}
    try {
      const classFile = path.join(tempDir, `${className}.class`);
      if (fs.existsSync(classFile)) fs.unlinkSync(classFile);
    } catch (_) {}
  }
}

// --- Competition: Array Count (random numbers) ---
async function checkCompetitionArrayCount(code, question) {
  const feedback = [];
  let structureCorrect = true;

  // No hardcoded answer
  const hardcodedCount = new RegExp(`count\\s*=\\s*${question.expectedCount}\\s*;`);
  if (hardcodedCount.test(code)) {
    feedback.push('✗ ANTI-CHEAT: Hardcoded count detected!');
    structureCorrect = false;
  }

  // Must loop through the array
  if (/for\s*\(/.test(code) || /while\s*\(/.test(code)) {
    feedback.push('✓ Loop found.');
  } else {
    feedback.push('✗ Must use a loop to iterate through the array.');
    structureCorrect = false;
  }

  // Must compare against threshold
  if (/(numbers\s*\[|threshold)/.test(code) && /[><]=?/.test(code)) {
    feedback.push('✓ Comparison with threshold found.');
  } else {
    feedback.push('✗ Must compare array elements against threshold.');
    structureCorrect = false;
  }

  // Block dangerous ops
  if (/(Runtime|ProcessBuilder|System\.exit|\.exec\(|reflect|FileWriter)/i.test(code)) {
    feedback.push('✗ SECURITY VIOLATION: blocked operation detected.');
    structureCorrect = false;
  }

  let outputCorrect = false;
  try {
    const execResult = await executeCompetitionArrayCount(code, question);
    if (execResult.success) {
      feedback.push(`✓ Correct count: ${execResult.count}`);
      outputCorrect = true;
    } else {
      feedback.push('✗ ' + execResult.error);
    }
  } catch (err) {
    feedback.push('✗ Execution error: ' + err.message);
  }

  const correct = structureCorrect && outputCorrect;
  return {
    correct,
    feedback: correct ? 'Correct! Count is right!' : 'Not correct yet. Check your counting logic.',
    detailedFeedback: feedback
  };
}

async function executeCompetitionArrayCount(userCode, question) {
  const tempDir = path.join(__dirname, 'temp');
  const uniqueId = Date.now() + '_' + Math.random().toString(36).substr(2, 9);
  const className = `CompCount_${uniqueId}`;
  const filePath = path.join(tempDir, `${className}.java`);

  try {
    if (!fs.existsSync(tempDir)) fs.mkdirSync(tempDir, { recursive: true });

    const importPattern = /^\s*import\s+[\w.*]+\s*;/gm;
    const imports = userCode.match(importPattern) || [];
    let cleaned = userCode.replace(importPattern, '').trim()
      .replace(/int\s*\[\s*\]\s*numbers\s*=\s*\{[^}]*\}\s*;/gi, '')
      .replace(/int\s+threshold\s*=\s*\d+\s*;/gi, '')
      .replace(/int\s+(count)\s*=/gi, '$1 =')
      .replace(/Runtime\s*\./gi, '// BLOCKED:')
      .replace(/System\.exit/gi, '// BLOCKED:')
      .replace(/ProcessBuilder/gi, '// BLOCKED:')
      .replace(/FileWriter|FileReader|BufferedWriter|PrintWriter/gi, '// BLOCKED:')
      .trim();

    const arrayLiteral = `{${question.array.join(', ')}}`;

    const wrappedCode = `
${imports.join('\n')}
import java.util.*;

public class ${className} {
    public static void run() {
        int[] numbers = ${arrayLiteral};
        int threshold = ${question.threshold};
        int count = 0;

        // USER CODE
        ${cleaned}

        System.out.println("COUNT:" + count);
    }
}
`;
    fs.writeFileSync(filePath, wrappedCode);
    execSync(`javac "${filePath}"`, { cwd: tempDir, timeout: 5000 });

    const output = execSync(
      `java -cp "${__dirname}${path.delimiter}${tempDir}" TestRunner ${className}`,
      { timeout: 5000, encoding: 'utf8' }
    );

    const countLine = output.split('\n').find(l => l.startsWith('COUNT:'));
    if (!countLine) return { success: false, error: 'No COUNT output. Make sure int count = 0 is in your code and you do not redefine it.' };

    const count = parseInt(countLine.replace('COUNT:', '').trim());
    if (count !== question.expectedCount) {
      return { success: false, error: `Wrong count. Expected ${question.expectedCount}, got ${count}.` };
    }
    return { success: true, count };

  } catch (err) {
    const msg = err.stderr ? err.stderr.toString() : err.message;
    return { success: false, error: 'Compilation/execution error: ' + msg.substring(0, 200) };
  } finally {
    try { if (fs.existsSync(filePath)) fs.unlinkSync(filePath); } catch (_) {}
    try {
      const classFile = path.join(tempDir, `${className}.class`);
      if (fs.existsSync(classFile)) fs.unlinkSync(classFile);
    } catch (_) {}
  }
}

// ============================================================
// SINGLE-PLAYER TASK VALIDATORS
// ============================================================

// Answer checking logic
async function checkGrocerySortingTask(code) {
  const feedback = [];
  let correct = true;
  let structureCorrect = true;

  // Check 1: Must NOT hardcode sorted items or exact price values in sorted order
  const hardcodedSortedPattern = /(Cheese.*6\.3.*Eggs.*4\.8|items\.add.*Cheese.*6\.3.*items\.add.*Eggs.*4\.8)/i;
  // Also check for hardcoded price sequence (the sorted order prices)
  const hardcodedPriceSequence = /(6\.3[0]?\s*[,;]?\s*4\.8[0]?\s*[,;]?\s*3\.5[0]?\s*[,;]?\s*3\.1[0]?\s*[,;]?\s*2\.2[0]?)/i;
  if (hardcodedSortedPattern.test(code) || hardcodedPriceSequence.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You cannot hardcode items in sorted order!');
    feedback.push('  You must use the provided unsorted list and implement actual sorting logic.');
    structureCorrect = false;
  } else {
    feedback.push('✓ Good! No hardcoded sorted items detected.');
  }

  // Check 2: Must have nested loops for sorting
  const nestedLoopPattern = /for\s*\([^)]*\)[^{]*\{[\s\S]*?for\s*\(/i;
  if (nestedLoopPattern.test(code)) {
    feedback.push('✓ Excellent! You used nested for loops for sorting.');
  } else {
    feedback.push('✗ Missing: You need to use nested for loops for manual sorting.');
    structureCorrect = false;
  }

  // Check 3: MUST NOT use built-in sort methods
  const builtInSortPattern = /(Collections\.sort|\.sort\(|Comparator|comparingDouble|Arrays\.sort|\.sorted\()/i;
  if (builtInSortPattern.test(code)) {
    feedback.push('✗ Error: You used built-in sort methods. Implement your own sorting algorithm!');
    structureCorrect = false;
  } else {
    feedback.push('✓ Good! You\'re implementing your own sorting logic.');
  }

  // Check 4: Must use swapping/exchange logic
  const swapPattern = /(temp|swap|exchange|\.set\s*\([^)]*\))/i;
  if (swapPattern.test(code)) {
    feedback.push('✓ Good! You implemented swapping/exchange logic.');
  } else {
    feedback.push('✗ Missing: Your sorting should involve swapping or exchanging elements.');
    structureCorrect = false;
  }

  // Check 5: Must use comparison operators for prices
  const comparisonPattern = /(\.price\s*[><]=?|[><]=?\s*.*\.price)/i;
  if (comparisonPattern.test(code)) {
    feedback.push('✓ Good! You compared item prices correctly.');
  } else {
    feedback.push('✗ Missing: You need to compare item prices to sort them.');
    structureCorrect = false;
  }

  // Check 6: ANTI-CHEAT - Block dangerous operations (same as Task 2)
  const dangerousPattern = /(Runtime|ProcessBuilder|System\.exit|\.exec\(|Class\.forName|getClass\(\)|reflect|FileWriter|FileReader|PrintWriter)/i;
  if (dangerousPattern.test(code)) {
    feedback.push('✗ SECURITY VIOLATION: Dangerous operations detected and blocked!');
    structureCorrect = false;
  }

  // Check 7: ANTI-CHEAT - Block attempts to modify the items list inappropriately
  const listModificationPattern = /(items\s*=\s*new|items\.clear|items\.remove|items\.add)/i;
  if (listModificationPattern.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You cannot recreate or modify the predefined items list!');
    feedback.push('  Use the items list as-is and implement sorting by swapping elements.');
    structureCorrect = false;
  }

  // Check 8: ANTI-CHEAT - Block System.out manipulation (printing fake results)
  const printManipulationPattern = /(System\.out\.println\s*\(\s*["']INITIAL:|System\.out\.println\s*\(\s*["']SORTED:|System\.out\.println\s*\(\s*["']\[)/i;
  if (printManipulationPattern.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You cannot print fake validation outputs!');
    structureCorrect = false;
  }

  // Dynamic anti-cheating validation
  let outputCorrect = false;
  try {
    const executionResult = await executeWithReflection(code);
    
    if (executionResult.success) {
      feedback.push('✓ Perfect! Your code produces the CORRECT OUTPUT (sorted correctly)!');
      feedback.push(`   Initial: ${executionResult.initialOrder || 'N/A'}`);
      feedback.push(`   Final: ${executionResult.output}`);
      outputCorrect = true;
    } else {
      feedback.push('✗ ' + executionResult.error);
    }
  } catch (error) {
    feedback.push('✗ Error running your code: ' + error.message);
  }

  // Final verdict: need BOTH structure correct AND output correct
  correct = structureCorrect && outputCorrect;

  // Generate appropriate message
  let finalMessage;
  if (correct) {
    finalMessage = 'Correct! Your code works perfectly and follows proper sorting principles!';
  } else if (outputCorrect && !structureCorrect) {
    finalMessage = 'Your output is correct, BUT you must use proper manual sorting (nested for loops, no built-in sort, no hardcoding)!';
  } else if (!outputCorrect && structureCorrect) {
    finalMessage = 'Your code structure looks good, BUT the output is incorrect. Check your sorting logic!';
  } else {
    finalMessage = 'Not quite right. Check both your sorting method AND output below.';
  }

  return {
    correct,
    feedback: finalMessage,
    detailedFeedback: feedback
  };
}

// NEW TASK: Budget Calculator Validation - REQUIRES HashMap usage
async function checkBudgetCalculatorTask(code) {
  const feedback = [];
  let correct = true;
  let structureCorrect = true;

  // STEP 1: Static analysis for HashMap-based budget calculation

  // Check 1: MUST use HashMap for categoryTotals
  const hashMapPattern = /(HashMap|Map)\s*<\s*String\s*,\s*Double\s*>/i;
  const categoryTotalsPattern = /categoryTotals/i;
  if (hashMapPattern.test(code) && categoryTotalsPattern.test(code)) {
    feedback.push('✓ Excellent! You used HashMap for tracking category totals.');
  } else {
    feedback.push('✗ Required: You MUST use a HashMap<String, Double> named categoryTotals.');
    feedback.push('  This task teaches you how to use HashMaps for data aggregation.');
    structureCorrect = false;
  }

  // Check 2: Must use HashMap .get() and .put() methods
  const getPattern = /categoryTotals\.get\s*\(/i;
  const putPattern = /categoryTotals\.put\s*\(/i;
  if (getPattern.test(code) && putPattern.test(code)) {
    feedback.push('✓ Good! You used HashMap get() and put() methods correctly.');
  } else {
    feedback.push('✗ Missing: You need to use categoryTotals.get() and categoryTotals.put() to update totals.');
    structureCorrect = false;
  }

  // Check 3: Must use for-each loop to iterate through expenses
  const forEachPattern = /for\s*\(\s*Expense\s+\w+\s*:\s*expenses\s*\)/i;
  if (forEachPattern.test(code)) {
    feedback.push('✓ Good! You used a for-each loop to iterate through expenses.');
  } else {
    feedback.push('✗ Missing: Use a for-each loop: for (Expense expense : expenses)');
    structureCorrect = false;
  }

  // Check 4: Must iterate through HashMap using keySet()
  const keySetPattern = /categoryTotals\.keySet\s*\(\)/i;
  if (keySetPattern.test(code)) {
    feedback.push('✓ Good! You used keySet() to iterate through HashMap keys.');
  } else {
    feedback.push('✗ Missing: Use categoryTotals.keySet() to loop through categories for budget comparison.');
    structureCorrect = false;
  }

  // Check 5: Must compare with budgetLimits
  const budgetComparePattern = /budgetLimits\.get\s*\(/i;
  if (budgetComparePattern.test(code)) {
    feedback.push('✓ Good! You compared totals against budget limits.');
  } else {
    feedback.push('✗ Missing: Compare each category total with budgetLimits.get(category).');
    structureCorrect = false;
  }

  // Check 6: Must use conditional for budget status check
  const budgetCheckPattern = /if\s*\(\s*\w+\s*<=\s*\w+|if\s*\(\s*spent\s*<=\s*budget/i;
  if (budgetCheckPattern.test(code)) {
    feedback.push('✓ Good! You checked if spending is within budget limits.');
  } else {
    feedback.push('✗ Missing: Check if spent <= budget for each category.');
    structureCorrect = false;
  }

  // Check 7: ANTI-CHEAT - Must NOT hardcode final totals
  const exactAnswerPattern = /(34\.55|11\.20|21\.99|9\.15)/;
  if (exactAnswerPattern.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You cannot hardcode the final totals!');
    feedback.push('  You must calculate totals from the provided expense list.');
    structureCorrect = false;
  } else {
    feedback.push('✓ Good! No hardcoded totals detected.');
  }

  // Check 8: MUST NOT use individual category variables (old approach)
  const oldApproachPattern = /(foodTotal|transportTotal|entertainmentTotal|suppliesTotal)\s*=/i;
  if (oldApproachPattern.test(code)) {
    feedback.push('✗ Error: Do NOT use separate variables like foodTotal, transportTotal, etc.');
    feedback.push('  Use a HashMap<String, Double> categoryTotals instead!');
    structureCorrect = false;
  }

  // Check 9: MUST NOT use built-in stream operations
  const streamPattern = /(\.stream\(\)|\.filter\(|\.reduce\(|\.collect\()/i;
  if (streamPattern.test(code)) {
    feedback.push('✗ Error: You used advanced stream operations. Use basic loops and HashMaps!');
    structureCorrect = false;
  } else {
    feedback.push('✓ Good! You\'re using fundamental programming concepts.');
  }

  // Check 10: ANTI-CHEAT - Block dangerous operations
  const dangerousPattern = /(Runtime|ProcessBuilder|System\.exit|\.exec\(|Class\.forName|getClass\(\)|reflect|FileWriter|FileReader|PrintWriter)/i;
  if (dangerousPattern.test(code)) {
    feedback.push('✗ SECURITY VIOLATION: Dangerous operations detected and blocked!');
    structureCorrect = false;
  }

  // Check 11: ANTI-CHEAT - Block attempts to modify the expense list or budgetLimits
  const listModificationPattern = /(expenses\s*=|expenses\.clear|expenses\.remove|expenses\.set\s*\(|expenses\.add|budgetLimits\s*=\s*new)/i;
  if (listModificationPattern.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You cannot modify the predefined expense list or budget limits!');
    structureCorrect = false;
  }

  // Check 12: ANTI-CHEAT - Block System.out manipulation (printing fake results)
  const printManipulationPattern = /(System\.out\.println\s*\(\s*["']CATEGORY_|System\.out\.println\s*\(\s*["']BUDGET_|System\.out\.println\s*\(\s*["']TOTAL_)/i;
  if (printManipulationPattern.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You cannot print fake validation outputs!');
    structureCorrect = false;
  }

  // STEP 2: Dynamic execution with REFLECTION
  let outputCorrect = false;
  try {
    const executionResult = await executeWithReflectionBudget(code);

    if (executionResult.success) {
      feedback.push('✓ Perfect! Your code produces the CORRECT BUDGET CALCULATIONS!');
      feedback.push(`   Food: $${executionResult.food} (Budget: $40.00)`);
      feedback.push(`   Transport: $${executionResult.transport} (Budget: $15.00)`);
      feedback.push(`   Entertainment: $${executionResult.entertainment} (Budget: $25.00)`);
      feedback.push(`   Supplies: $${executionResult.supplies} (Budget: $12.00)`);
      outputCorrect = true;
    } else {
      feedback.push('✗ ' + executionResult.error);
    }
  } catch (error) {
    feedback.push('✗ Error running your code: ' + error.message);
  }

  // Final verdict
  correct = structureCorrect && outputCorrect;

  let finalMessage;
  if (correct) {
    finalMessage = 'Excellent! You successfully created a budget calculator using HashMaps!';
  } else if (outputCorrect && !structureCorrect) {
    finalMessage = 'Your calculations are correct, BUT you must use HashMap methods properly (get, put, keySet)!';
  } else if (!outputCorrect && structureCorrect) {
    finalMessage = 'Your code structure looks good, BUT the calculations are incorrect. Check your logic!';
  } else {
    finalMessage = 'Not quite right. Check both your HashMap usage AND calculation logic below.';
  }

  return {
    correct,
    feedback: finalMessage,
    detailedFeedback: feedback
  };
}

// Execute user's Java code using REFLECTION with PREDEFINED LIST for anti-cheating
async function executeWithReflection(userCode) {
  const tempDir = path.join(__dirname, 'temp');
  const uniqueId = Date.now() + '_' + Math.random().toString(36).substr(2, 9);
  const className = `UserCode_${uniqueId}`;
  const fileName = `${className}.java`;
  const filePath = path.join(tempDir, fileName);

  try {
    // Create temp directory if it doesn't exist
    if (!fs.existsSync(tempDir)) {
      fs.mkdirSync(tempDir, { recursive: true });
    }

    // Extract import statements from user code
    const importPattern = /^\s*import\s+[\w.*]+\s*;/gm;
    const imports = userCode.match(importPattern) || [];
    const codeWithoutImports = userCode.replace(importPattern, '').trim();

    // ANTI-CHEATING: Remove any hardcoded item creation and dangerous operations from user code
    const cleanedUserCode = codeWithoutImports
      // Remove attempts to recreate the items list
      .replace(/items\.add\s*\([^)]*\)\s*;/gi, '') // Remove items.add() calls
      .replace(/new\s+GroceryItem\s*\([^)]*\)/gi, '') // Remove new GroceryItem() calls
      .replace(/List<GroceryItem>\s+items\s*=\s*new\s+ArrayList<>\(\)\s*;/gi, '') // Remove list creation
      .replace(/ArrayList<GroceryItem>\s+items\s*=\s*new\s+ArrayList<>\(\)\s*;/gi, '') // Remove ArrayList creation
      .replace(/class\s+GroceryItem\s*\{[\s\S]*?\}/gi, '') // Remove GroceryItem class definition
      // Remove attempts to clear or reassign the items list
      .replace(/items\s*=\s*new\s+ArrayList/gi, '// BLOCKED: ')
      .replace(/items\.clear\s*\(\)/gi, '// BLOCKED: ')
      .replace(/items\.remove/gi, '// BLOCKED: ')
      // Block reflection or runtime manipulation attempts
      .replace(/Class\s*\./gi, '// BLOCKED: ')
      .replace(/\.getClass\s*\(\)/gi, '// BLOCKED: ')
      .replace(/Runtime\s*\./gi, '// BLOCKED: ')
      .replace(/System\.exit/gi, '// BLOCKED: ')
      .replace(/ProcessBuilder/gi, '// BLOCKED: ')
      // Block file operations
      .replace(/FileWriter|FileReader|BufferedWriter|PrintWriter/gi, '// BLOCKED: ')
      .replace(/java\.io\./gi, '// BLOCKED: ')
      .replace(/java\.nio\./gi, '// BLOCKED: ')
      // Block fake output printing
      .replace(/System\.out\.println\s*\(\s*["']INITIAL:/gi, '// BLOCKED: ')
      .replace(/System\.out\.println\s*\(\s*["']SORTED:/gi, '// BLOCKED: ')
      .trim();

    // Wrap user code with PREDEFINED UNSORTED LIST
    const wrappedCode = `
${imports.join('\n')}
import java.util.*;

class GroceryItem {
    String name;
    double price;
    
    GroceryItem(String name, double price) {
        this.name = name;
        this.price = price;
    }
    
    @Override
    public String toString() {
        return name + ":" + price;
    }
}

public class ${className} {
    public static void run() {
        // PREDEFINED UNSORTED LIST - Cannot be modified by user
        List<GroceryItem> items = new ArrayList<>();
        items.add(new GroceryItem("Milk", 3.50));
        items.add(new GroceryItem("Bread", 2.20));
        items.add(new GroceryItem("Eggs", 4.80));
        items.add(new GroceryItem("Cheese", 6.30));
        items.add(new GroceryItem("Apples", 3.10));
        
        // Print initial unsorted order for verification
        System.out.println("INITIAL:" + items.toString());
        
        // USER CODE STARTS HERE - can only modify the sorting logic
        ${cleanedUserCode}
        // USER CODE ENDS HERE
        
        // Print final sorted order
        System.out.println("SORTED:" + items.toString());
        
        // Print individual items for legacy compatibility
        for (int i = 0; i < items.size(); i++) {
            GroceryItem item = items.get(i);
            System.out.println(item.name + ":" + item.price);
        }
    }
}
`;

    fs.writeFileSync(filePath, wrappedCode);

    // Compile the user's code
    execSync(`javac "${filePath}"`, { 
      cwd: tempDir,
      timeout: 5000 
    });

    // Use TestRunner with reflection
    const output = execSync(`java -cp "${__dirname}${path.delimiter}${tempDir}" TestRunner ${className}`, {
      timeout: 5000,
      encoding: 'utf-8'
    });

    // Clean up
    fs.unlinkSync(filePath);
    const classFilePath = path.join(tempDir, `${className}.class`);
    if (fs.existsSync(classFilePath)) {
      fs.unlinkSync(classFilePath);
    }

    // Parse output to verify anti-cheating measures
    const outputLines = output.trim().split('\n');
    let initialOrder = '';
    let finalOrder = '';
    let sortedItems = [];
    
    for (let line of outputLines) {
      line = line.trim();
      if (line.startsWith('INITIAL:')) {
        initialOrder = line.substring(8);
      } else if (line.startsWith('SORTED:')) {
        finalOrder = line.substring(7);
      } else if (line.includes(':') && !line.startsWith('INITIAL:') && !line.startsWith('SORTED:')) {
        sortedItems.push(line);
      }
    }

    // ANTI-CHEATING VALIDATION 1: Verify initial order was not tampered with
    const expectedInitialOrder = '[Milk:3.5, Bread:2.2, Eggs:4.8, Cheese:6.3, Apples:3.1]';
    if (!initialOrder.includes('Milk:3.5') || !initialOrder.includes('Bread:2.2')) {
      return {
        success: false,
        error: 'Anti-cheat violation: Initial list was modified. You must use the provided list as-is!'
      };
    }

    // ANTI-CHEATING VALIDATION 2: Verify the list was actually sorted (not recreated)
    const expectedSortedOrder = [
      'Cheese:6.3',
      'Eggs:4.8', 
      'Milk:3.5',
      'Apples:3.1',
      'Bread:2.2'
    ];

    const isCorrect = expectedSortedOrder.every((expected, index) => {
      return sortedItems[index] && sortedItems[index].includes(expected);
    });

    if (!isCorrect) {
      return {
        success: false,
        error: `Incorrect sort order. Expected: Cheese, Eggs, Milk, Apples, Bread (highest to lowest price). Got: ${sortedItems.join(', ')}`
      };
    }

    // ANTI-CHEATING VALIDATION 3: Check that actual sorting occurred
    if (finalOrder === initialOrder) {
      return {
        success: false,
        error: 'No sorting detected. Your code must actually rearrange the items by price!'
      };
    }

    return {
      success: true,
      output: sortedItems.join(', '),
      initialOrder: initialOrder,
      finalOrder: finalOrder
    };

  } catch (error) {
    // Clean up on error
    try {
      if (fs.existsSync(filePath)) fs.unlinkSync(filePath);
      const classFilePath = path.join(tempDir, `${className}.class`);
      if (fs.existsSync(classFilePath)) fs.unlinkSync(classFilePath);
    } catch (cleanupError) {
      // Ignore cleanup errors
    }

    return {
      success: false,
      error: error.message || 'Compilation or execution error'
    };
  }
}

// REFLECTION LOGIC for budget task - REQUIRES HashMap usage
async function executeWithReflectionBudget(userCode) {
  const tempDir = path.join(__dirname, 'temp');
  const uniqueId = Date.now() + '_' + Math.random().toString(36).substr(2, 9);
  const className = `BudgetCode_${uniqueId}`;
  const fileName = `${className}.java`;
  const filePath = path.join(tempDir, fileName);

  try {
    if (!fs.existsSync(tempDir)) {
      fs.mkdirSync(tempDir, { recursive: true });
    }

    // Extract imports
    const importPattern = /^\s*import\s+[\w.*]+\s*;/gm;
    const imports = userCode.match(importPattern) || [];
    const codeWithoutImports = userCode.replace(importPattern, '').trim();

    // ANTI-CHEATING: Clean user code to prevent manipulation
    let cleanedUserCode = codeWithoutImports
      // Remove attempts to recreate the expense list or budgetLimits
      .replace(/expenses\.add\s*\([^)]*\)\s*;/gi, '')
      .replace(/new\s+Expense\s*\([^)]*\)/gi, '')
      .replace(/List<Expense>\s+expenses\s*=\s*new\s+ArrayList<>\(\)\s*;/gi, '')
      .replace(/budgetLimits\s*=\s*new\s+HashMap/gi, '// BLOCKED: ')
      .replace(/budgetLimits\.put\s*\(/gi, '// BLOCKED: ')
      // Remove attempts to clear or modify the expenses list
      .replace(/expenses\s*=\s*new\s+ArrayList/gi, '// BLOCKED: ')
      .replace(/expenses\.clear\s*\(\)/gi, '// BLOCKED: ')
      .replace(/expenses\.remove/gi, '// BLOCKED: ')
      .replace(/expenses\.set\s*\(/gi, '// BLOCKED: ')
      // Block reflection or runtime manipulation attempts
      .replace(/Class\s*\./gi, '// BLOCKED: ')
      .replace(/\.getClass\s*\(\)/gi, '// BLOCKED: ')
      .replace(/Runtime\s*\./gi, '// BLOCKED: ')
      .replace(/System\.exit/gi, '// BLOCKED: ')
      .replace(/ProcessBuilder/gi, '// BLOCKED: ')
      // Block file operations
      .replace(/FileWriter|FileReader|BufferedWriter|PrintWriter/gi, '// BLOCKED: ')
      .replace(/java\.io\./gi, '// BLOCKED: ')
      .replace(/java\.nio\./gi, '// BLOCKED: ')
      .trim();

    // Wrap with predefined expense data and HashMap structure
    const wrappedCode = `
${imports.join('\n')}
import java.util.*;

class Expense {
    String description;
    String category;
    double amount;

    Expense(String description, String category, double amount) {
        this.description = description;
        this.category = category;
        this.amount = amount;
    }
}

public class ${className} {
    public static void run() {
        // PREDEFINED EXPENSE LIST - John's weekly expenses
        List<Expense> expenses = new ArrayList<>();
        expenses.add(new Expense("Lunch at cafeteria", "food", 8.50));
        expenses.add(new Expense("Bus ticket", "transport", 2.30));
        expenses.add(new Expense("Coffee with friends", "food", 4.20));
        expenses.add(new Expense("Movie ticket", "entertainment", 12.00));
        expenses.add(new Expense("Notebook", "supplies", 3.75));
        expenses.add(new Expense("Dinner ingredients", "food", 15.60));
        expenses.add(new Expense("Uber ride", "transport", 8.90));
        expenses.add(new Expense("Gaming subscription", "entertainment", 9.99));
        expenses.add(new Expense("Pens and pencils", "supplies", 5.40));
        expenses.add(new Expense("Snacks", "food", 6.25));

        // PREDEFINED BUDGET LIMITS - DO NOT MODIFY
        HashMap<String, Double> budgetLimits = new HashMap<>();
        budgetLimits.put("food", 40.0);
        budgetLimits.put("transport", 15.0);
        budgetLimits.put("entertainment", 25.0);
        budgetLimits.put("supplies", 12.0);

        System.out.println("INITIAL_EXPENSES:" + expenses.size());

        // USER CODE STARTS HERE
        ${cleanedUserCode}
        // USER CODE ENDS HERE

        // Print results for validation (extract from categoryTotals HashMap)
        try {
            System.out.println("CATEGORY_FOOD:" + categoryTotals.get("food"));
            System.out.println("CATEGORY_TRANSPORT:" + categoryTotals.get("transport"));
            System.out.println("CATEGORY_ENTERTAINMENT:" + categoryTotals.get("entertainment"));
            System.out.println("CATEGORY_SUPPLIES:" + categoryTotals.get("supplies"));
        } catch (Exception e) {
            System.out.println("ERROR: categoryTotals HashMap not properly initialized");
        }
    }
}
`;

    fs.writeFileSync(filePath, wrappedCode);
    execSync(`javac "${filePath}"`, { cwd: tempDir, timeout: 5000 });

    const output = execSync(`java -cp "${__dirname}${path.delimiter}${tempDir}" TestRunner ${className}`, {
      timeout: 5000,
      encoding: 'utf-8'
    });

    // Cleanup
    fs.unlinkSync(filePath);
    const classFilePath = path.join(tempDir, `${className}.class`);
    if (fs.existsSync(classFilePath)) fs.unlinkSync(classFilePath);

    // Parse output for validation
    const outputLines = output.trim().split('\n');
    let foodTotal = 0, transportTotal = 0, entertainmentTotal = 0, suppliesTotal = 0;

    outputLines.forEach(line => {
      if (line.startsWith('CATEGORY_FOOD:')) foodTotal = parseFloat(line.substring(14));
      if (line.startsWith('CATEGORY_TRANSPORT:')) transportTotal = parseFloat(line.substring(19));
      if (line.startsWith('CATEGORY_ENTERTAINMENT:')) entertainmentTotal = parseFloat(line.substring(23));
      if (line.startsWith('CATEGORY_SUPPLIES:')) suppliesTotal = parseFloat(line.substring(18));
    });

    // Expected totals (calculated from predefined data)
    const expectedTotals = {
      food: 34.55,      // 8.50 + 4.20 + 15.60 + 6.25
      transport: 11.20, // 2.30 + 8.90
      entertainment: 21.99, // 12.00 + 9.99
      supplies: 9.15    // 3.75 + 5.40
    };

    // Validate calculations (allow small floating point differences)
    const tolerance = 0.01;
    const foodCorrect = Math.abs(foodTotal - expectedTotals.food) <= tolerance;
    const transportCorrect = Math.abs(transportTotal - expectedTotals.transport) <= tolerance;
    const entertainmentCorrect = Math.abs(entertainmentTotal - expectedTotals.entertainment) <= tolerance;
    const suppliesCorrect = Math.abs(suppliesTotal - expectedTotals.supplies) <= tolerance;

    if (!(foodCorrect && transportCorrect && entertainmentCorrect && suppliesCorrect)) {
      return {
        success: false,
        error: `Incorrect calculations. Expected: Food=$34.55, Transport=$11.20, Entertainment=$21.99, Supplies=$9.15. Got: Food=$${foodTotal}, Transport=$${transportTotal}, Entertainment=$${entertainmentTotal}, Supplies=$${suppliesTotal}`
      };
    }

    return {
      success: true,
      food: foodTotal.toFixed(2),
      transport: transportTotal.toFixed(2),
      entertainment: entertainmentTotal.toFixed(2),
      supplies: suppliesTotal.toFixed(2)
    };

  } catch (error) {
    // Cleanup on error
    try {
      if (fs.existsSync(filePath)) fs.unlinkSync(filePath);
      const classFilePath = path.join(tempDir, `${className}.class`);
      if (fs.existsSync(classFilePath)) fs.unlinkSync(classFilePath);
    } catch (cleanupError) {
      // Ignore cleanup errors
    }

    return {
      success: false,
      error: error.message || 'Compilation or execution error'
    };
  }
}

// NEW TASK: Binary Search Validation
async function checkBinarySearchTask(code) {
  const feedback = [];
  let correct = true;
  let structureCorrect = true;

  // Check 1: ANTI-CHEAT - Must NOT hardcode the answer
  const hardcodedAnswerPattern = /(foundIndex\s*=\s*7\s*;|result\s*=\s*7\s*;|index\s*=\s*7\s*;)/i;
  if (hardcodedAnswerPattern.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You cannot hardcode the answer!');
    feedback.push('  You must implement actual binary search logic.');
    structureCorrect = false;
  } else {
    feedback.push('✓ Good! No hardcoded answer detected.');
  }

  // Check 2: Must use while loop for binary search
  const whileLoopPattern = /while\s*\(/i;
  if (whileLoopPattern.test(code)) {
    feedback.push('✓ Good! You used a while loop for the search.');
  } else {
    feedback.push('✗ Missing: Binary search requires a while loop.');
    structureCorrect = false;
  }

  // Check 3: Must have left/right or low/high pointers
  const pointerPattern = /(left|right|low|high|start|end)/i;
  if (pointerPattern.test(code)) {
    feedback.push('✓ Good! You used boundary pointers for binary search.');
  } else {
    feedback.push('✗ Missing: You need left/right (or low/high) pointers to track search boundaries.');
    structureCorrect = false;
  }

  // Check 4: Must calculate mid point
  const midPattern = /(mid|middle)\s*=/i;
  if (midPattern.test(code)) {
    feedback.push('✓ Good! You calculated the mid point.');
  } else {
    feedback.push('✗ Missing: Binary search requires calculating a mid point.');
    structureCorrect = false;
  }

  // Check 5: Must NOT use built-in binary search
  const builtInPattern = /(Arrays\.binarySearch|Collections\.binarySearch|\.binarySearch\()/i;
  if (builtInPattern.test(code)) {
    feedback.push('✗ Error: You used built-in binary search. Implement your own!');
    structureCorrect = false;
  } else {
    feedback.push('✓ Good! You\'re implementing your own binary search.');
  }

  // Check 6: Must NOT use linear search patterns (comprehensive detection)
  // Pattern A: Any for loop iterating from 0 with simple increment (linear traversal)
  const linearForPattern = /for\s*\(\s*(int\s+)?\w+\s*=\s*0\s*;\s*\w+\s*<[^;]+;\s*\w+\s*\+\+\s*\)/i;
  // Pattern B: While loop with simple counter increment (not mid-based)
  const linearWhilePattern = /while\s*\([^)]*\)\s*\{[^}]*(?<!\w)(i|j|k|idx|index|counter)\s*\+\+/i;
  // Pattern C: Checking EVERY element sequentially with studentIds[i], studentIds[j], etc.
  const sequentialAccessPattern = /studentIds\s*\[\s*(i|j|k|idx|index|counter)\s*\]/i;
  // Pattern D: Using indexOf or contains (built-in linear methods)
  const builtInLinearPattern = /(\.indexOf\s*\(|\.contains\s*\(|\.find\s*\()/i;

  // Check: If they have a for loop BUT also have mid calculation, it's probably OK (recursive binary search setup)
  const hasMidCalculation = /(mid|middle)\s*=/.test(code);
  const hasForLoop = linearForPattern.test(code);
  const hasSequentialAccess = sequentialAccessPattern.test(code);

  // Linear search detection: for loop with sequential access but NO mid calculation
  if (hasForLoop && hasSequentialAccess && !hasMidCalculation) {
    feedback.push('✗ Error: You\'re using linear search (iterating through elements one by one). Use binary search instead!');
    structureCorrect = false;
  } else if (builtInLinearPattern.test(code)) {
    feedback.push('✗ Error: You cannot use built-in methods like indexOf() or contains(). Implement binary search manually!');
    structureCorrect = false;
  } else if (linearWhilePattern.test(code) && !hasMidCalculation) {
    feedback.push('✗ Error: Your while loop appears to be a linear search (incrementing through all elements). Binary search should use mid point calculation!');
    structureCorrect = false;
  }

  // Check 7: ANTI-CHEAT - Block dangerous operations
  const dangerousPattern = /(Runtime|ProcessBuilder|System\.exit|\.exec\(|Class\.forName|getClass\(\)|reflect|FileWriter|FileReader|PrintWriter)/i;
  if (dangerousPattern.test(code)) {
    feedback.push('✗ SECURITY VIOLATION: Dangerous operations detected and blocked!');
    structureCorrect = false;
  }

  // Check 8: ANTI-CHEAT - Block fake output printing
  const printManipulationPattern = /(System\.out\.println\s*\(\s*["']FOUND_INDEX:|System\.out\.println\s*\(\s*["']SEARCH_)/i;
  if (printManipulationPattern.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You cannot print fake validation outputs!');
    structureCorrect = false;
  }

  // STEP 2: Dynamic execution
  let outputCorrect = false;
  try {
    const executionResult = await executeWithReflectionBinarySearch(code);

    if (executionResult.success) {
      feedback.push('✓ Perfect! Your binary search found the correct index!');
      feedback.push(`   Target ID: 220045678`);
      feedback.push(`   Found at index: ${executionResult.foundIndex}`);
      feedback.push(`   Search steps taken: ${executionResult.steps || 'N/A'}`);
      outputCorrect = true;
    } else {
      feedback.push('✗ ' + executionResult.error);
    }
  } catch (error) {
    feedback.push('✗ Error running your code: ' + error.message);
  }

  // Final verdict
  correct = structureCorrect && outputCorrect;

  let finalMessage;
  if (correct) {
    finalMessage = 'Excellent! You successfully found the student using binary search! John can now return the coursework.';
  } else if (outputCorrect && !structureCorrect) {
    finalMessage = 'You found the correct index, BUT you must use proper binary search (while loop, mid calculation, no built-in methods)!';
  } else if (!outputCorrect && structureCorrect) {
    finalMessage = 'Your code structure looks good, BUT the result is incorrect. Check your binary search logic!';
  } else {
    finalMessage = 'Not quite right. Check both your binary search implementation AND the result below.';
  }

  return {
    correct,
    feedback: finalMessage,
    detailedFeedback: feedback
  };
}

// Execute binary search code with reflection
async function executeWithReflectionBinarySearch(userCode) {
  const tempDir = path.join(__dirname, 'temp');
  const uniqueId = Date.now() + '_' + Math.random().toString(36).substr(2, 9);
  const className = `BinarySearchCode_${uniqueId}`;
  const fileName = `${className}.java`;
  const filePath = path.join(tempDir, fileName);

  try {
    if (!fs.existsSync(tempDir)) {
      fs.mkdirSync(tempDir, { recursive: true });
    }

    // Extract imports
    const importPattern = /^\s*import\s+[\w.*]+\s*;/gm;
    const imports = userCode.match(importPattern) || [];
    const codeWithoutImports = userCode.replace(importPattern, '').trim();

    // ANTI-CHEATING: Clean user code
    let cleanedUserCode = codeWithoutImports
      // Remove attempts to recreate the array
      .replace(/int\s*\[\s*\]\s*studentIds\s*=\s*\{[^}]*\}\s*;/gi, '')
      .replace(/int\s+targetId\s*=\s*\d+\s*;/gi, '')
      // Convert variable declarations to assignments for foundIndex
      .replace(/int\s+(foundIndex)\s*=/gi, '$1 =')
      // Block dangerous operations
      .replace(/Class\s*\./gi, '// BLOCKED: ')
      .replace(/\.getClass\s*\(\)/gi, '// BLOCKED: ')
      .replace(/Runtime\s*\./gi, '// BLOCKED: ')
      .replace(/System\.exit/gi, '// BLOCKED: ')
      .replace(/ProcessBuilder/gi, '// BLOCKED: ')
      .replace(/FileWriter|FileReader|BufferedWriter|PrintWriter/gi, '// BLOCKED: ')
      .replace(/java\.io\./gi, '// BLOCKED: ')
      .replace(/java\.nio\./gi, '// BLOCKED: ')
      // Block built-in binary search
      .replace(/Arrays\.binarySearch/gi, '// BLOCKED: ')
      .replace(/Collections\.binarySearch/gi, '// BLOCKED: ')
      .trim();

    // Wrap with predefined data
    const wrappedCode = `
${imports.join('\n')}
import java.util.*;

public class ${className} {
    public static void run() {
        // PREDEFINED SORTED ARRAY - CS Student IDs
        int[] studentIds = {
            210012345, 210034567, 210056789, 210078901,
            220011111, 220022222, 220033333, 220045678,
            220056789, 220067890, 220078901, 220089012,
            230012345, 230023456, 230034567, 230045678
        };

        int targetId = 220045678;  // The ID on the lost coursework

        // Default result
        int foundIndex = -1;
        int searchSteps = 0;

        System.out.println("ARRAY_LENGTH:" + studentIds.length);
        System.out.println("TARGET_ID:" + targetId);

        // USER CODE STARTS HERE
        ${cleanedUserCode}
        // USER CODE ENDS HERE

        // Print results for validation
        System.out.println("FOUND_INDEX:" + foundIndex);
        System.out.println("SEARCH_STEPS:" + searchSteps);

        // Verify the found index is correct
        if (foundIndex >= 0 && foundIndex < studentIds.length) {
            System.out.println("VALUE_AT_INDEX:" + studentIds[foundIndex]);
        } else {
            System.out.println("VALUE_AT_INDEX:NOT_FOUND");
        }
    }
}
`;

    fs.writeFileSync(filePath, wrappedCode);
    execSync(`javac "${filePath}"`, { cwd: tempDir, timeout: 5000 });

    const output = execSync(`java -cp "${__dirname}${path.delimiter}${tempDir}" TestRunner ${className}`, {
      timeout: 5000,
      encoding: 'utf-8'
    });

    // Cleanup
    fs.unlinkSync(filePath);
    const classFilePath = path.join(tempDir, `${className}.class`);
    if (fs.existsSync(classFilePath)) fs.unlinkSync(classFilePath);

    // Parse output for validation
    const outputLines = output.trim().split('\n');
    let foundIndex = -1;
    let valueAtIndex = '';
    let searchSteps = 0;

    outputLines.forEach(line => {
      if (line.startsWith('FOUND_INDEX:')) foundIndex = parseInt(line.substring(12));
      if (line.startsWith('VALUE_AT_INDEX:')) valueAtIndex = line.substring(15);
      if (line.startsWith('SEARCH_STEPS:')) searchSteps = parseInt(line.substring(13));
    });

    // Expected: targetId 220045678 is at index 7
    const expectedIndex = 7;
    const expectedValue = '220045678';
    // For 16 elements, binary search should take at most log2(16) + 1 = 5 steps
    // Allow up to 6 steps for slight implementation variations
    const maxAllowedSteps = 6;

    if (foundIndex !== expectedIndex) {
      return {
        success: false,
        error: `Incorrect index. Expected index 7 for student ID 220045678. Got index: ${foundIndex}`
      };
    }

    if (valueAtIndex !== expectedValue) {
      return {
        success: false,
        error: `The value at your found index doesn't match the target. Expected 220045678, got: ${valueAtIndex}`
      };
    }

    // ANTI-CHEAT: Check if too many steps were taken (linear search disguised)
    // If searchSteps > 0 (user tracked steps) and it's excessive, flag it
    if (searchSteps > maxAllowedSteps) {
      return {
        success: false,
        error: `Too many search steps (${searchSteps}). Binary search on 16 elements should take at most ${maxAllowedSteps} steps. Are you using linear search?`,
        steps: searchSteps
      };
    }

    return {
      success: true,
      foundIndex: foundIndex,
      steps: searchSteps > 0 ? searchSteps : 'Not tracked'
    };

  } catch (error) {
    // Cleanup on error
    try {
      if (fs.existsSync(filePath)) fs.unlinkSync(filePath);
      const classFilePath = path.join(tempDir, `${className}.class`);
      if (fs.existsSync(classFilePath)) fs.unlinkSync(classFilePath);
    } catch (cleanupError) {
      // Ignore cleanup errors
    }

    return {
      success: false,
      error: error.message || 'Compilation or execution error'
    };
  }
}

// NEW TASK: Tree Traversal - Course Prerequisites
async function checkTreeTraversalTask(code) {
  const feedback = [];
  let correct = true;
  let structureCorrect = true;

  // Check 1: Must define a TreeNode class or use the provided one
  const treeNodePattern = /class\s+TreeNode|TreeNode\s+\w+\s*=/i;
  if (treeNodePattern.test(code)) {
    feedback.push('✓ Good! You are working with TreeNode structure.');
  } else {
    feedback.push('✗ Missing: You need to use the TreeNode class to build the tree.');
    structureCorrect = false;
  }

  // Check 2: Must implement post-order traversal (recursive pattern)
  const postOrderPattern = /(postOrder|traversePostOrder|postOrderTraversal)/i;
  const recursivePattern = /void\s+\w+\s*\([^)]*TreeNode[^)]*\)[\s\S]*?\{[\s\S]*?\1\s*\(/i;
  const leftRightRootPattern = /\.left[\s\S]{0,100}\.right[\s\S]{0,100}\.course|left[\s\S]{0,100}right[\s\S]{0,100}node\.course/i;

  if (postOrderPattern.test(code) || leftRightRootPattern.test(code)) {
    feedback.push('✓ Good! You implemented post-order traversal pattern.');
  } else {
    feedback.push('✗ Missing: Implement post-order traversal (left -> right -> root).');
    structureCorrect = false;
  }

  // Check 3: Must use recursion
  const recursionPattern = /(\w+)\s*\([^)]*\)\s*\{[\s\S]*?\1\s*\(/;
  if (recursionPattern.test(code)) {
    feedback.push('✓ Good! You used recursion for tree traversal.');
  } else {
    feedback.push('✗ Missing: Tree traversal should use recursion.');
    structureCorrect = false;
  }

  // Check 4: Must check prerequisites against completed courses
  const prerequisiteCheckPattern = /(completedCourses\.contains|contains\s*\(|\.contains\s*\()/i;
  if (prerequisiteCheckPattern.test(code)) {
    feedback.push('✓ Good! You checked completed courses against prerequisites.');
  } else {
    feedback.push('✗ Missing: Check if prerequisites are in completedCourses list.');
    structureCorrect = false;
  }

  // Check 5: Must build the tree structure
  const treeBuildPattern = /(\.left\s*=|\.right\s*=|new\s+TreeNode)/i;
  if (treeBuildPattern.test(code)) {
    feedback.push('✓ Good! You built the prerequisite tree structure.');
  } else {
    feedback.push('✗ Missing: Build the tree by setting left and right children.');
    structureCorrect = false;
  }

  // Check 6: ANTI-CHEAT - Must NOT hardcode the traversal order
  const hardcodedOrderPattern = /(MATH101.*MATH102.*MATH201.*MATH103.*MATH104|"MATH101".*"MATH102".*"MATH201")/i;
  if (hardcodedOrderPattern.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You cannot hardcode the traversal order!');
    structureCorrect = false;
  }

  // Check 7: ANTI-CHEAT - Must NOT hardcode canTake result
  const hardcodedResultPattern = /(canTake\s*=\s*false\s*;|canTakeMATH301\s*=\s*false)/i;
  // Only flag if they ONLY have this without any logic
  const hasLogicPattern = /if\s*\([^)]*completedCourses/i;
  if (hardcodedResultPattern.test(code) && !hasLogicPattern.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You must calculate canTake based on prerequisites!');
    structureCorrect = false;
  }

  // Check 8: ANTI-CHEAT - Block dangerous operations
  const dangerousPattern = /(Runtime|ProcessBuilder|System\.exit|\.exec\(|Class\.forName|getClass\(\)|reflect|FileWriter|FileReader|PrintWriter)/i;
  if (dangerousPattern.test(code)) {
    feedback.push('✗ SECURITY VIOLATION: Dangerous operations detected and blocked!');
    structureCorrect = false;
  }

  // Check 9: ANTI-CHEAT - Block fake output printing
  const printManipulationPattern = /(System\.out\.println\s*\(\s*["']TRAVERSAL_ORDER:|System\.out\.println\s*\(\s*["']CAN_TAKE:|System\.out\.println\s*\(\s*["']MISSING_)/i;
  if (printManipulationPattern.test(code)) {
    feedback.push('✗ ANTI-CHEAT VIOLATION: You cannot print fake validation outputs!');
    structureCorrect = false;
  }

  // STEP 2: Dynamic execution
  let outputCorrect = false;
  try {
    const executionResult = await executeWithReflectionTree(code);

    if (executionResult.success) {
      feedback.push('✓ Perfect! Your tree traversal produced the correct results!');
      feedback.push(`   Post-order: ${executionResult.traversalOrder}`);
      feedback.push(`   Can take MATH301: ${executionResult.canTake}`);
      feedback.push(`   Missing prerequisite: ${executionResult.missingCourse || 'None'}`);
      outputCorrect = true;
    } else {
      feedback.push('✗ ' + executionResult.error);
    }
  } catch (error) {
    feedback.push('✗ Error running your code: ' + error.message);
  }

  // Final verdict
  correct = structureCorrect && outputCorrect;

  let finalMessage;
  if (correct) {
    finalMessage = 'Excellent! You successfully implemented tree traversal and helped John plan his courses!';
  } else if (outputCorrect && !structureCorrect) {
    finalMessage = 'Your output is correct, BUT you must use proper tree traversal with recursion!';
  } else if (!outputCorrect && structureCorrect) {
    finalMessage = 'Your code structure looks good, BUT the traversal or prerequisite check is incorrect.';
  } else {
    finalMessage = 'Not quite right. Check both your tree traversal implementation AND the output below.';
  }

  return {
    correct,
    feedback: finalMessage,
    detailedFeedback: feedback
  };
}

// Execute tree traversal code with reflection
async function executeWithReflectionTree(userCode) {
  const tempDir = path.join(__dirname, 'temp');
  const uniqueId = Date.now() + '_' + Math.random().toString(36).substr(2, 9);
  const className = `TreeCode_${uniqueId}`;
  const fileName = `${className}.java`;
  const filePath = path.join(tempDir, fileName);

  try {
    if (!fs.existsSync(tempDir)) {
      fs.mkdirSync(tempDir, { recursive: true });
    }

    // Extract imports
    const importPattern = /^\s*import\s+[\w.*]+\s*;/gm;
    const imports = userCode.match(importPattern) || [];
    const codeWithoutImports = userCode.replace(importPattern, '').trim();

    // ANTI-CHEATING: Clean user code
    let cleanedUserCode = codeWithoutImports
      // Remove attempts to modify completedCourses
      .replace(/completedCourses\s*=\s*new/gi, '// BLOCKED: ')
      .replace(/completedCourses\.add\s*\(/gi, '// BLOCKED: ')
      .replace(/completedCourses\.clear/gi, '// BLOCKED: ')
      // Block dangerous operations
      .replace(/Class\s*\./gi, '// BLOCKED: ')
      .replace(/\.getClass\s*\(\)/gi, '// BLOCKED: ')
      .replace(/Runtime\s*\./gi, '// BLOCKED: ')
      .replace(/System\.exit/gi, '// BLOCKED: ')
      .replace(/ProcessBuilder/gi, '// BLOCKED: ')
      .replace(/FileWriter|FileReader|BufferedWriter|PrintWriter/gi, '// BLOCKED: ')
      .replace(/java\.io\./gi, '// BLOCKED: ')
      .replace(/java\.nio\./gi, '// BLOCKED: ')
      .trim();

    // Extract method definitions from user code (they need to be at class level, not inside run())
    // This function finds balanced braces to extract complete method bodies
    function extractMethods(code) {
      const methods = [];
      // Match method signature: optional 'static', 'void', method name, parameters, opening brace
      const methodStartRegex = /(?:static\s+)?void\s+(\w+)\s*\([^)]*\)\s*\{/g;
      let match;

      while ((match = methodStartRegex.exec(code)) !== null) {
        const startIndex = match.index;
        const openBraceIndex = code.indexOf('{', startIndex);

        // Find matching closing brace
        let braceCount = 1;
        let i = openBraceIndex + 1;
        while (i < code.length && braceCount > 0) {
          if (code[i] === '{') braceCount++;
          else if (code[i] === '}') braceCount--;
          i++;
        }

        if (braceCount === 0) {
          const methodCode = code.substring(startIndex, i);
          methods.push(methodCode);
        }
      }
      return methods;
    }

    // Split user code into method definitions and other code
    let methodDefinitions = '';
    let mainCode = cleanedUserCode;

    // Find and extract method definitions
    const methodMatches = extractMethods(cleanedUserCode);
    if (methodMatches.length > 0) {
      methodMatches.forEach(method => {
        // Add 'static' if not present (needed for calling from static run())
        let staticMethod = method;
        if (!method.trim().startsWith('static')) {
          staticMethod = 'static ' + method;
        }
        methodDefinitions += '\n    ' + staticMethod.replace(/\n/g, '\n    ') + '\n';
        // Remove the method from main code
        mainCode = mainCode.replace(method, '');
      });
    }

    // Clean up mainCode (remove extra blank lines)
    mainCode = mainCode.replace(/\n\s*\n\s*\n/g, '\n\n').trim();

    // Wrap with predefined tree structure and data
    const wrappedCode = `
${imports.join('\n')}
import java.util.*;

class TreeNode {
    String course;
    String name;
    TreeNode left;
    TreeNode right;

    TreeNode(String course, String name) {
        this.course = course;
        this.name = name;
        this.left = null;
        this.right = null;
    }
}

public class ${className} {
    // Variables for collecting results
    static List<String> traversalResult = new ArrayList<>();
    static boolean canTakeMATH301 = true;
    static String missingCourse = "";

    // PREDEFINED: John's completed courses (static so methods can access)
    static List<String> completedCourses = new ArrayList<>();

    // USER-DEFINED METHODS (extracted from user code)
    ${methodDefinitions}

    public static void run() {
        // Initialize completed courses
        completedCourses.add("MATH101");
        completedCourses.add("MATH102");
        completedCourses.add("MATH103");
        // Note: MATH104 is NOT completed!

        System.out.println("COMPLETED_COURSES:" + completedCourses);

        // USER CODE STARTS HERE (statements only, methods extracted above)
        ${mainCode}
        // USER CODE ENDS HERE

        // Print results for validation
        System.out.println("TRAVERSAL_ORDER:" + String.join(",", traversalResult));
        System.out.println("CAN_TAKE_MATH301:" + canTakeMATH301);
        System.out.println("MISSING_COURSE:" + missingCourse);
    }
}
`;

    fs.writeFileSync(filePath, wrappedCode);
    execSync(`javac "${filePath}"`, { cwd: tempDir, timeout: 10000 });

    const output = execSync(`java -cp "${__dirname}${path.delimiter}${tempDir}" TestRunner ${className}`, {
      timeout: 5000,
      encoding: 'utf-8'
    });

    // Cleanup
    fs.unlinkSync(filePath);
    const classFilePath = path.join(tempDir, `${className}.class`);
    if (fs.existsSync(classFilePath)) fs.unlinkSync(classFilePath);

    // Parse output for validation
    const outputLines = output.trim().split('\n');
    let traversalOrder = '';
    let canTake = '';
    let missingCourse = '';

    outputLines.forEach(line => {
      if (line.startsWith('TRAVERSAL_ORDER:')) traversalOrder = line.substring(16);
      if (line.startsWith('CAN_TAKE_MATH301:')) canTake = line.substring(17);
      if (line.startsWith('MISSING_COURSE:')) missingCourse = line.substring(15);
    });

    // Expected post-order traversal: MATH101, MATH102, MATH201, MATH103, MATH104, MATH202, MATH301
    const expectedTraversal = 'MATH101,MATH102,MATH201,MATH103,MATH104,MATH202,MATH301';
    const expectedCanTake = 'false';
    const expectedMissing = 'MATH104';

    // Validate traversal order
    if (traversalOrder !== expectedTraversal) {
      return {
        success: false,
        error: `Incorrect traversal order. Expected post-order: ${expectedTraversal}. Got: ${traversalOrder || 'empty'}`
      };
    }

    // Validate canTake result
    if (canTake !== expectedCanTake) {
      return {
        success: false,
        error: `Incorrect prerequisite check. John is missing MATH104, so canTakeMATH301 should be false. Got: ${canTake}`
      };
    }

    // Validate missing course identification
    if (missingCourse !== expectedMissing && missingCourse !== '') {
      // Allow empty if they correctly identified canTake as false
      // But ideally they should identify MATH104
    }

    return {
      success: true,
      traversalOrder: traversalOrder,
      canTake: canTake,
      missingCourse: missingCourse || 'MATH104'
    };

  } catch (error) {
    // Cleanup on error
    try {
      if (fs.existsSync(filePath)) fs.unlinkSync(filePath);
      const classFilePath = path.join(tempDir, `${className}.class`);
      if (fs.existsSync(classFilePath)) fs.unlinkSync(classFilePath);
    } catch (cleanupError) {
      // Ignore cleanup errors
    }

    return {
      success: false,
      error: error.message || 'Compilation or execution error'
    };
  }
}

// Health check
app.get('/api/health', (req, res) => {
  res.json({ 
    status: 'Server running', 
    timestamp: new Date().toISOString(),
    activeCompetitions: competitions.size,
    waitingPlayers: waitingPlayers.length,
    mongodb: mongoose.connection.readyState === 1 ? 'connected' : 'disconnected'
  });
});

// Start server 
server.listen(PORT, () => {
  console.log(`Server running on http://localhost:${PORT}`);
  console.log('Competition system ready with anti-cheating measures');
});

module.exports = app;