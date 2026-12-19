# 2048 Game in JavaFX

This is a JavaFX implementation of the popular **2048 puzzle game**, where the objective is to slide tiles on a grid to combine them into a tile with the value **2048**. This implementation includes animations, styling, and responsive UI design, offering an enjoyable experience for players.

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Preview](#preview)
- [Gameplay](#gameplay)
- [Objective](#objective)
- [Controls](#controls)
- [How It Works](#how-it-works)
- [Code Structure](#code-structure)
- [Styling](#styling)
- [Installation](#installation)
- [Usage](#usage)
- [File Structure](#file-structure)
- [Known Issues](#known-issues)
- [Contributing](#contributing)
- [License](#license)
- [Acknowledgments](#acknowledgments)

## Overview

The 2048 game is a single-player sliding block puzzle game where the player combines tiles to create a tile with the value **2048**. Choose a 3x3, 4x4, or 5x5 grid before starting; tiles slide in four directions (Up, Down, Left, Right). When two tiles with the same value collide, they merge into a single tile with double the value. The game continues until no valid moves are left.

**Architecture**: `Main` manages the JavaFX screens and difficulty selection, `Game2048` renders the interactive board and animations, `GameBoard` handles size-independent game rules, and JDBC repositories handle account and result persistence. `Model`, `Controller`, and `View` remain available for the original separated game-logic implementation.

**Technology Stack**: Java 22+, JavaFX, SQLite via JDBC, Maven, and JUnit. The application UI uses JavaFX controls; CSS and the bundled Poppins fonts provide styling.

## Features

- **Interactive Gameplay**: Use arrow keys to move tiles (Up, Down, Left, Right).
- **Three Difficulties**: Easy uses a 3x3 board, Medium uses 4x4, and Hard uses 5x5.
- **Score Tracking**: Displays current and best scores at the top of the game.
- **Responsive UI**:
  - Animated tile movements and merging effects.
  - Color-coded tiles based on values for easy recognition.
  - Modern styling with rounded borders and proper alignment.
- **Game State Management**:
  - Automatically adds new tiles after each move.
  - Checks for available moves and detects game over conditions.
- **Accounts and persistence**:
  - Register and log in with a locally stored account.
  - Edit or delete an account; passwords are stored as salted PBKDF2 hashes.
  - Completed games are saved to SQLite and remain available after restart.
- **Statistics and records**:
  - Review personal game history and daily score totals.
  - Search the leaderboard by username, filter by minimum score or difficulty, and sort by score or date.
  - Edit and delete your own saved results.
  - Store board size with each result; existing SQLite results are migrated as 4x4.
- **Intelligent Animations**:
  - Smooth scaling animations for tile appearances and merges.
  - Dynamic color updates based on tile values.
- **Build Automation**:
  - Maven project configuration for easy setup and dependency management.
  - JUnit testing for validating game logic and state transitions.

## Preview

### Welcome Screen

<p align="center">
  <img src="img/welcome.png" alt="2048 Game in JavaFX" width="70%" style="border-radius: 8px">
</p>

### Game Interface

<p align="center">
  <img src="img/ui.png" alt="2048 Game in JavaFX" width="70%" style="border-radius: 8px">
</p>

### Instructions Interface

<p align="center">
  <img src="img/instructions.png" alt="2048 Game in JavaFX" width="70%" style="border-radius: 8px">
</p>

## Gameplay

### Objective

Combine tiles with the same value to create a tile with the value **2048** or higher. The game ends when no valid moves are left.

> **Note:** The game can be won by creating a tile with the value **2048** or higher. The player can continue playing even after reaching the 2048 tile.

### Controls

- **Arrow Keys**:
  - **Up**: Moves all tiles upward.
  - **Down**: Moves all tiles downward.
  - **Left**: Moves all tiles to the left.
  - **Right**: Moves all tiles to the right.
- **New Game** Button: Resets the game.
- **Exit Game** Button: Closes the application.

## How It Works

### Game Mechanics

1. **Sliding and Merging**:
  - Tiles slide in the direction of the arrow key pressed.
  - Tiles with the same value merge into one tile, doubling their value.
  - A tile can merge only once per move.
2. **Adding New Tiles**:
  - After every valid move, a new tile (value `2` or `4`) appears in a random empty spot.
3. **Game Over**:
  - The game checks for possible moves after each action.
  - If no moves are available (all tiles are full and non-mergeable), the game ends.

### Code Structure

The active application uses JavaFX screens in `Main`, a JavaFX board in `Game2048`, and a separate size-independent game engine in `GameBoard`. The legacy `Model`, `Controller`, and `View` classes remain separate and are not wired into the main application. The key components are:

#### **1. Class: `Game2048`**
This is the main class responsible for rendering the game grid, handling user inputs, managing the board state, and applying animations.

Key Components:
- **Grid Management**:
  - Receives the selected board size and creates a matching grid of JavaFX tiles.
  - `tiles`: 2D array of `StackPane` objects representing the UI tiles.
- **UI Elements**:
  - `scoreLabel`: Displays the current score.
  - `bestScoreLabel`: Displays the best score achieved.
- **Tile Colors**:
  - Dynamically updates colors and text based on tile values.
- **Animations**:
  - Smooth scaling animations for tile appearances and merges.

#### 2. **Class: `Main`**
This is the application entry point and builds the authentication, menu, game, statistics, leaderboard, and account screens using JavaFX controls.

Key Components:
- **JavaFX Setup**:
  - Configures screen navigation, difficulty selection, and SQLite repositories.
  - Saves completed games with their board size and displays personal statistics and leaderboard data.

#### **3. Class: `GameBoard`**
This JavaFX-independent game engine creates 3x3, 4x4, or 5x5 boards and implements movement, merging, scoring, random tile placement, and game-over detection.

#### 4. **Maven XML Configuration: `pom.xml`**
This file contains the Maven project configuration, including dependencies for JavaFX, SQLite JDBC, and JUnit.

Key Components:
- **JavaFX Dependencies**:
  - Includes JavaFX modules for controls and FXML.
  - Configures the JavaFX plugin for running the application.
- **JUnit Dependency**:
  - Adds JUnit for testing the game logic.
  - Configures the Maven Surefire plugin for running tests.

#### 5. **Controller, Model, and View Classes**
These classes follow the MVC pattern for managing game logic, UI interactions, and rendering.

Key Components:
- **Controller**:
  - Handles user inputs and game actions.
  - Updates the model and view based on user interactions.
- **Model**:
  - Manages the game state and logic.
  - Checks for valid moves and game over conditions.
- **View**:
  - Renders the game grid and UI elements.
  - Updates the UI based on the model state.

### Styling

The game is styled with modern aesthetics, featuring:
- Rounded borders for tiles and buttons.
- Background colors based on tile values.
- Proper alignment of header (title, score, and best score).
- Button styles with hover effects.

**Color Codes for Tiles:**
- `2`: Light cream (`#eee4da`)
- `4`: Pale beige (`#ede0c8`)
- `8`: Light orange (`#f2b179`)
- Higher values progressively darker and more vibrant.

## Installation

1. **Clone the Repository**:
   ```bash
   git clone https://github.com/hoangsonww/Game-2048-JavaFX.git
   cd Game-2048-JavaFX
   ```

2. **Install a JDK**:
  - Use JDK 22 or newer. Maven resolves JavaFX and SQLite dependencies.
  - Ensure `JAVA_HOME` points to the JDK installation directory; the Maven wrapper requires it.
  - On Windows, use `mvnw.cmd`; on macOS/Linux, use `./mvnw`.

3. **Run the Game**:
  - Windows: `mvnw.cmd clean javafx:run`
  - macOS/Linux: `./mvnw clean javafx:run`
  - Run tests with `mvnw.cmd test` or `./mvnw test`.
  - The game window will open, and you can start playing immediately.

## Usage

### Running the Game

1. Register an account or sign in.
2. Select **Easy**, **Medium**, or **Hard** in the main menu, then choose **Начать игру**.
3. Use the arrow keys to move and merge tiles.
4. Completed games are saved automatically; view them in **Моя статистика** or **Таблица рекордов**.
5. The SQLite database is created at `%USERPROFILE%\.game2048\game2048.db` on Windows or `~/.game2048/game2048.db` on macOS/Linux.

## File Structure

The project structure is organized as follows:

```
src/
├── main/java/org/example/game2048javafx/
│   ├── Main.java                 # JavaFX screens and navigation
│   ├── Game2048.java             # Existing board, controls, and animations
│   ├── GameBoard.java            # Size-independent game rules
│   ├── Difficulty.java           # Easy, Medium, and Hard board sizes
│   ├── Model.java                # 2048 game model
│   ├── Database.java             # SQLite schema and connection
│   ├── UserRepository.java       # User CRUD and authentication
│   └── GameResultRepository.java # Result CRUD, search, filters, and sorting
└── test/java/org/example/game2048javafx/
    ├── GameBoardTest.java
    ├── ModelTest.java
    └── PersistenceTest.java
```

## Known Issues

1. **Game Freezing**:
  - Ensure animations do not block the main UI thread.
2. **Performance**:
  - For extremely high tile values, UI updates may lag.

## Contributing

Feel free to contribute to this project! Open issues, submit pull requests, or suggest new features.

1. **Fork the Repository**:
   ```bash
   git fork https://github.com/hoangsonww/Game-2048-JavaFX.git
   ```

2. **Create a New Branch**:
   ```bash
   git checkout -b feature/feature-branch-name
   ```

3. **Commit and Push**:
   ```bash
   git add .
   git commit -m "Add your message here"
   git push origin feature/feature-branch-name
   ```

4. **Submit a Pull Request**:
  - Open a pull request on GitHub describing your changes.

5. **We will review your PR** and merge it if it meets the project's guidelines!

## License

This project is licensed under the [MIT License](LICENSE).

## Acknowledgments

- Inspired by the original 2048 game.
- Built with love using JavaFX.
- Author: [Son Nguyen](https://github.com/hoangsonww)

Enjoy playing 2048 in JavaFX! If you encounter any issues, feel free to raise them in the repository.

---

**Happy Coding! 🚀**
