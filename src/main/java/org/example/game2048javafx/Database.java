package org.example.game2048javafx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database implements AutoCloseable {
  private final Connection connection;

  public Database() throws SQLException {
    this(defaultJdbcUrl());
  }

  public Database(String jdbcUrl) throws SQLException {
    connection = DriverManager.getConnection(jdbcUrl);
    try (Statement statement = connection.createStatement()) {
      statement.execute("PRAGMA foreign_keys = ON");
      statement.execute(
          "CREATE TABLE IF NOT EXISTS users ("
              + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
              + "username TEXT NOT NULL COLLATE NOCASE UNIQUE, "
              + "password_salt TEXT NOT NULL, "
              + "password_hash TEXT NOT NULL, "
              + "created_at TEXT NOT NULL DEFAULT (datetime('now')))");
      statement.execute(
          "CREATE TABLE IF NOT EXISTS game_results ("
              + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
              + "user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, "
              + "score INTEGER NOT NULL CHECK(score >= 0), "
              + "max_tile INTEGER NOT NULL CHECK(max_tile >= 0), "
              + "board_size INTEGER NOT NULL DEFAULT 4 CHECK(board_size IN (3, 4, 5)), "
              + "played_at TEXT NOT NULL DEFAULT (datetime('now')))");
      ensureBoardSizeColumn();
      statement.execute(
          "CREATE INDEX IF NOT EXISTS idx_game_results_user_id ON game_results(user_id)");
      statement.execute(
          "CREATE INDEX IF NOT EXISTS idx_game_results_score ON game_results(score DESC)");
    } catch (SQLException exception) {
      connection.close();
      throw exception;
    }
  }

  Connection connection() {
    return connection;
  }

  private void ensureBoardSizeColumn() throws SQLException {
    boolean boardSizeExists = false;
    try (Statement statement = connection.createStatement();
        ResultSet columns = statement.executeQuery("PRAGMA table_info(game_results)")) {
      while (columns.next()) {
        if ("board_size".equals(columns.getString("name"))) {
          boardSizeExists = true;
          break;
        }
      }
    }
    if (!boardSizeExists) {
      try (Statement statement = connection.createStatement()) {
        statement.execute(
            "ALTER TABLE game_results ADD COLUMN board_size INTEGER NOT NULL DEFAULT 4 "
                + "CHECK(board_size IN (3, 4, 5))");
      }
    }
  }

  @Override
  public void close() throws SQLException {
    connection.close();
  }

  private static String defaultJdbcUrl() throws SQLException {
    Path databasePath = Path.of(System.getProperty("user.home"), ".game2048", "game2048.db");
    try {
      Files.createDirectories(databasePath.getParent());
    } catch (IOException exception) {
      throw new SQLException("Unable to create the database directory.", exception);
    }
    return "jdbc:sqlite:" + databasePath;
  }
}
