package org.example.game2048javafx;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class GameResultRepository {
  private final Database database;

  public GameResultRepository(Database database) {
    this.database = database;
  }

  public GameResult create(long userId, int score, int maxTile) throws SQLException {
    return create(userId, score, maxTile, 4);
  }

  public GameResult create(long userId, int score, int maxTile, int boardSize)
      throws SQLException {
    validateResult(score, maxTile, boardSize);
    String sql =
        "INSERT INTO game_results(user_id, score, max_tile, board_size) VALUES(?, ?, ?, ?)";
    try (PreparedStatement statement =
        database.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      statement.setLong(1, userId);
      statement.setInt(2, score);
      statement.setInt(3, maxTile);
      statement.setInt(4, boardSize);
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        if (keys.next()) {
          return findById(keys.getLong(1))
              .orElseThrow(() -> new SQLException("Created game result could not be loaded."));
        }
      }
    }
    throw new SQLException("The database did not return the new game result ID.");
  }

  public Optional<GameResult> findById(long id) throws SQLException {
    String sql = selectResultsSql() + " WHERE g.id = ?";
    try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
      statement.setLong(1, id);
      try (ResultSet result = statement.executeQuery()) {
        return result.next() ? Optional.of(mapResult(result)) : Optional.empty();
      }
    }
  }

  public List<GameResult> findByUserId(long userId) throws SQLException {
    String sql = selectResultsSql() + " WHERE g.user_id = ? ORDER BY g.played_at DESC, g.id DESC";
    List<GameResult> results = new ArrayList<>();
    try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
      statement.setLong(1, userId);
      try (ResultSet result = statement.executeQuery()) {
        while (result.next()) {
          results.add(mapResult(result));
        }
      }
    }
    return results;
  }

  public List<GameResult> search(String username, Integer minimumScore, ResultSort sort)
      throws SQLException {
    return search(username, minimumScore, sort, null);
  }

  public List<GameResult> search(
      String username, Integer minimumScore, ResultSort sort, Integer boardSize)
      throws SQLException {
    if (minimumScore != null && minimumScore < 0) {
      throw new IllegalArgumentException("Minimum score cannot be negative.");
    }
    if (boardSize != null) {
      Difficulty.fromBoardSize(boardSize);
    }
    ResultSort selectedSort = sort == null ? ResultSort.SCORE_DESC : sort;
    StringBuilder sql = new StringBuilder(selectResultsSql()).append(" WHERE 1 = 1");
    if (username != null && !username.isBlank()) {
      sql.append(" AND u.username LIKE ? ESCAPE '\\'");
    }
    if (minimumScore != null) {
      sql.append(" AND g.score >= ?");
    }
    if (boardSize != null) {
      sql.append(" AND g.board_size = ?");
    }
    sql.append(
        switch (selectedSort) {
          case SCORE_ASC -> " ORDER BY g.score ASC, g.played_at DESC";
          case DATE_DESC -> " ORDER BY g.played_at DESC, g.id DESC";
          case SCORE_DESC -> " ORDER BY g.score DESC, g.played_at DESC";
        });

    List<GameResult> results = new ArrayList<>();
    try (PreparedStatement statement =
        database.connection().prepareStatement(sql.toString())) {
      int parameter = 1;
      if (username != null && !username.isBlank()) {
        String escapedUsername =
            username.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        statement.setString(parameter++, "%" + escapedUsername + "%");
      }
      if (minimumScore != null) {
        statement.setInt(parameter++, minimumScore);
      }
      if (boardSize != null) {
        statement.setInt(parameter, boardSize);
      }
      try (ResultSet result = statement.executeQuery()) {
        while (result.next()) {
          results.add(mapResult(result));
        }
      }
    }
    return results;
  }

  public boolean update(long id, int score, int maxTile) throws SQLException {
    validateResult(score, maxTile);
    try (PreparedStatement statement =
        database
            .connection()
            .prepareStatement("UPDATE game_results SET score = ?, max_tile = ? WHERE id = ?")) {
      statement.setInt(1, score);
      statement.setInt(2, maxTile);
      statement.setLong(3, id);
      return statement.executeUpdate() == 1;
    }
  }

  public boolean delete(long id) throws SQLException {
    try (PreparedStatement statement =
        database.connection().prepareStatement("DELETE FROM game_results WHERE id = ?")) {
      statement.setLong(1, id);
      return statement.executeUpdate() == 1;
    }
  }

  private static String selectResultsSql() {
    return "SELECT g.id, g.user_id, u.username, g.score, g.max_tile, g.board_size, g.played_at "
        + "FROM game_results g JOIN users u ON u.id = g.user_id";
  }

  private static GameResult mapResult(ResultSet result) throws SQLException {
    return new GameResult(
        result.getLong("id"),
        result.getLong("user_id"),
        result.getString("username"),
        result.getInt("score"),
        result.getInt("max_tile"),
        result.getInt("board_size"),
        LocalDateTime.parse(result.getString("played_at").replace(' ', 'T')));
  }

  private static void validateResult(int score, int maxTile, int boardSize) {
    validateResult(score, maxTile);
    Difficulty.fromBoardSize(boardSize);
  }

  private static void validateResult(int score, int maxTile) {
    if (score < 0 || maxTile < 0) {
      throw new IllegalArgumentException("Score and maximum tile cannot be negative.");
    }
  }
}
