package org.example.game2048javafx;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class PersistenceTest {
  private Database database;
  private UserRepository users;
  private GameResultRepository results;

  @Before
  public void setUp() throws SQLException {
    database = new Database("jdbc:sqlite::memory:");
    users = new UserRepository(database);
    results = new GameResultRepository(database);
  }

  @After
  public void tearDown() throws SQLException {
    database.close();
  }

  @Test
  public void userCrudAndAuthenticationWork() throws SQLException {
    User created = users.create("player_one", "strong-pass-1");

    assertEquals("player_one", users.findById(created.id()).orElseThrow().username());
    assertTrue(users.authenticate("PLAYER_ONE", "strong-pass-1").isPresent());
    assertFalse(users.authenticate("player_one", "wrong-pass").isPresent());
    assertTrue(users.updateUsername(created.id(), "new_name"));
    assertTrue(users.updatePassword(created.id(), "new-strong-pass"));
    assertEquals("new_name", users.findAll().get(0).username());
    assertTrue(users.authenticate("new_name", "new-strong-pass").isPresent());

    assertTrue(users.delete(created.id()));
    assertFalse(users.findById(created.id()).isPresent());
  }

  @Test
  public void resultsCanBeCreatedSearchedSortedUpdatedAndDeleted() throws SQLException {
    User firstUser = users.create("alpha", "strong-pass-1");
    User secondUser = users.create("beta", "strong-pass-2");
    GameResult lowScore = results.create(firstUser.id(), 80, 16);
    GameResult easyScore = results.create(firstUser.id(), 40, 8, 3);
    GameResult highScore = results.create(secondUser.id(), 500, 128, 5);
    assertEquals(4, lowScore.boardSize());
    assertEquals(3, easyScore.boardSize());
    assertEquals(5, highScore.boardSize());

    List<GameResult> filtered =
        results.search("BET", 100, ResultSort.SCORE_DESC);
    assertEquals(1, filtered.size());
    assertEquals(highScore.id(), filtered.get(0).id());
    assertEquals(
        List.of(40, 80, 500),
        results.search("", null, ResultSort.SCORE_ASC).stream().map(GameResult::score).toList());
    assertEquals(
        List.of(5),
        results.search("", null, ResultSort.SCORE_DESC, 5).stream()
            .map(GameResult::boardSize).toList());
    assertTrue(results.search("%", null, ResultSort.SCORE_DESC).isEmpty());

    assertTrue(results.update(lowScore.id(), 200, 64));
    GameResult updated = results.findById(lowScore.id()).orElseThrow();
    assertEquals(200, updated.score());
    assertEquals(4, updated.boardSize());
    assertTrue(results.delete(highScore.id()));
    assertFalse(results.findById(highScore.id()).isPresent());
  }

  @Test
  public void migratesExistingResultsWithMediumBoardSize() throws Exception {
    Path databaseFile = Files.createTempFile("game2048-legacy-", ".db");
    String jdbcUrl = "jdbc:sqlite:" + databaseFile;
    try {
      try (Connection connection = DriverManager.getConnection(jdbcUrl);
          var statement = connection.createStatement()) {
        statement.execute(
            "CREATE TABLE users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "username TEXT NOT NULL COLLATE NOCASE UNIQUE, "
                + "password_salt TEXT NOT NULL, "
                + "password_hash TEXT NOT NULL, "
                + "created_at TEXT NOT NULL DEFAULT (datetime('now')))");
        statement.execute(
            "CREATE TABLE game_results ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, "
                + "score INTEGER NOT NULL CHECK(score >= 0), "
                + "max_tile INTEGER NOT NULL CHECK(max_tile >= 0), "
                + "played_at TEXT NOT NULL DEFAULT (datetime('now')))");
        statement.execute(
            "INSERT INTO users(id, username, password_salt, password_hash) "
                + "VALUES(1, 'legacy_user', 'salt', 'hash')");
        statement.execute(
            "INSERT INTO game_results(user_id, score, max_tile) VALUES(1, 120, 32)");
      }

      try (Database migratedDatabase = new Database(jdbcUrl)) {
        GameResult migrated =
            new GameResultRepository(migratedDatabase).findByUserId(1).get(0);
        assertEquals(120, migrated.score());
        assertEquals(4, migrated.boardSize());
      }
    } finally {
      Files.deleteIfExists(databaseFile);
    }
  }

  @Test
  public void deletingUserCascadesToTheirResults() throws SQLException {
    User user = users.create("cascade_user", "strong-pass-1");
    GameResult result = results.create(user.id(), 100, 32);

    assertTrue(users.delete(user.id()));

    assertFalse(results.findById(result.id()).isPresent());
    assertTrue(results.search("", null, ResultSort.SCORE_DESC).isEmpty());
  }

  @Test(expected = IllegalArgumentException.class)
  public void rejectsShortPasswords() throws SQLException {
    users.create("valid_name", "short");
  }
}
