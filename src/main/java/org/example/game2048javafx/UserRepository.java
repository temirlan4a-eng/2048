package org.example.game2048javafx;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class UserRepository {
  private final Database database;

  public UserRepository(Database database) {
    this.database = database;
  }

  public User create(String username, String password) throws SQLException {
    String normalizedUsername = validateUsername(username);
    validatePassword(password);
    PasswordHasher.PasswordHash passwordHash = PasswordHasher.hash(password);
    String sql =
        "INSERT INTO users(username, password_salt, password_hash) VALUES(?, ?, ?)";
    try (PreparedStatement statement =
        database.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, normalizedUsername);
      statement.setString(2, passwordHash.salt());
      statement.setString(3, passwordHash.hash());
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        if (keys.next()) {
          return findById(keys.getLong(1))
              .orElseThrow(() -> new SQLException("Created user could not be loaded."));
        }
      }
    }
    throw new SQLException("The database did not return the new user ID.");
  }

  public Optional<User> authenticate(String username, String password) throws SQLException {
    String sql = "SELECT id, username, password_salt, password_hash, created_at "
        + "FROM users WHERE username = ?";
    try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
      statement.setString(1, username == null ? "" : username.trim());
      try (ResultSet result = statement.executeQuery()) {
        if (!result.next()
            || !PasswordHasher.matches(
                password == null ? "" : password,
                result.getString("password_salt"),
                result.getString("password_hash"))) {
          return Optional.empty();
        }
        return Optional.of(mapUser(result));
      }
    }
  }

  public Optional<User> findById(long id) throws SQLException {
    try (PreparedStatement statement =
        database.connection().prepareStatement(
            "SELECT id, username, created_at FROM users WHERE id = ?")) {
      statement.setLong(1, id);
      try (ResultSet result = statement.executeQuery()) {
        return result.next() ? Optional.of(mapUser(result)) : Optional.empty();
      }
    }
  }

  public List<User> findAll() throws SQLException {
    List<User> users = new ArrayList<>();
    try (Statement statement = database.connection().createStatement();
        ResultSet result =
            statement.executeQuery("SELECT id, username, created_at FROM users ORDER BY username")) {
      while (result.next()) {
        users.add(mapUser(result));
      }
    }
    return users;
  }

  public boolean updateUsername(long id, String username) throws SQLException {
    String normalizedUsername = validateUsername(username);
    try (PreparedStatement statement =
        database.connection().prepareStatement("UPDATE users SET username = ? WHERE id = ?")) {
      statement.setString(1, normalizedUsername);
      statement.setLong(2, id);
      return statement.executeUpdate() == 1;
    }
  }

  public boolean updatePassword(long id, String password) throws SQLException {
    validatePassword(password);
    PasswordHasher.PasswordHash passwordHash = PasswordHasher.hash(password);
    try (PreparedStatement statement =
        database
            .connection()
            .prepareStatement(
                "UPDATE users SET password_salt = ?, password_hash = ? WHERE id = ?")) {
      statement.setString(1, passwordHash.salt());
      statement.setString(2, passwordHash.hash());
      statement.setLong(3, id);
      return statement.executeUpdate() == 1;
    }
  }

  public boolean delete(long id) throws SQLException {
    try (PreparedStatement statement =
        database.connection().prepareStatement("DELETE FROM users WHERE id = ?")) {
      statement.setLong(1, id);
      return statement.executeUpdate() == 1;
    }
  }

  private static User mapUser(ResultSet result) throws SQLException {
    return new User(
        result.getLong("id"),
        result.getString("username"),
        LocalDateTime.parse(result.getString("created_at").replace(' ', 'T')));
  }

  private static String validateUsername(String username) {
    String normalized = username == null ? "" : username.trim();
    if (!normalized.matches("[A-Za-z0-9_.-]{3,32}")) {
      throw new IllegalArgumentException(
          "Username must contain 3-32 letters, digits, dots, underscores or hyphens.");
    }
    return normalized;
  }

  private static void validatePassword(String password) {
    if (password == null || password.length() < 8) {
      throw new IllegalArgumentException("Password must contain at least 8 characters.");
    }
  }
}
