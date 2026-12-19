package org.example.game2048javafx;

import static org.junit.Assert.*;

import org.junit.Test;

public class GameBoardTest {
  @Test
  public void createsBoardsForEveryDifficulty() {
    for (int size : new int[] {3, 4, 5}) {
      GameBoard board = new GameBoard(size);

      assertEquals(size, board.size());
      assertEquals(size, board.cells().length);
      for (int[] row : board.cells()) {
        assertEquals(size, row.length);
      }
    }
  }

  @Test
  public void movesInEveryDirectionForEveryBoardSize() {
    for (int size : new int[] {3, 4, 5}) {
      GameBoard board = new GameBoard(size);

      board.cells()[size - 1][0] = 2;
      assertTrue(board.move("UP"));
      assertEquals(2, board.cells()[0][0]);

      board.reset();
      board.cells()[0][0] = 2;
      assertTrue(board.move("DOWN"));
      assertEquals(2, board.cells()[size - 1][0]);

      board.reset();
      board.cells()[0][size - 1] = 2;
      assertTrue(board.move("LEFT"));
      assertEquals(2, board.cells()[0][0]);

      board.reset();
      board.cells()[0][0] = 2;
      assertTrue(board.move("RIGHT"));
      assertEquals(2, board.cells()[0][size - 1]);
    }
  }

  @Test
  public void mergesTilesAndUpdatesScoreForEveryBoardSize() {
    for (int size : new int[] {3, 4, 5}) {
      GameBoard board = new GameBoard(size);
      board.cells()[0][0] = 2;
      board.cells()[0][1] = 2;

      assertTrue(board.move("LEFT"));
      assertArrayEquals(new int[] {4, 0, 0, 0, 0}, paddedRow(board.cells()[0]));
      assertEquals(4, board.score());
    }
  }

  @Test
  public void addsOneTileAndDoesNotAddTilesToAFullBoard() {
    for (int size : new int[] {3, 4, 5}) {
      GameBoard board = new GameBoard(size);
      board.addRandomTile();

      int occupied = 0;
      for (int[] row : board.cells()) {
        for (int value : row) {
          if (value != 0) {
            occupied++;
            assertTrue(value == 2 || value == 4);
          }
        }
      }
      assertEquals(1, occupied);

      for (int row = 0; row < board.size(); row++) {
        for (int col = 0; col < board.size(); col++) {
          board.cells()[row][col] = 2;
        }
      }
      board.addRandomTile();
      assertEquals(size * size, occupiedCount(board.cells()));
    }
  }

  @Test
  public void resetClearsCellsAndCurrentScore() {
    GameBoard board = new GameBoard(3);
    board.cells()[0][0] = 2;
    board.cells()[0][1] = 2;
    board.move("LEFT");

    board.reset();

    assertEquals(0, board.score());
    assertEquals(0, occupiedCount(board.cells()));
  }

  @Test
  public void detectsGameOverForEveryBoardSize() {
    for (int size : new int[] {3, 4, 5}) {
      GameBoard board = new GameBoard(size);
      for (int row = 0; row < size; row++) {
        for (int col = 0; col < size; col++) {
          board.cells()[row][col] = 1 << (row * size + col);
        }
      }

      assertTrue(board.isGameOver());
      board.cells()[0][1] = board.cells()[0][0];
      assertFalse(board.isGameOver());
      board.cells()[0][1] = 0;
      assertFalse(board.isGameOver());
    }
  }

  private static int[] paddedRow(int[] row) {
    int[] padded = new int[5];
    System.arraycopy(row, 0, padded, 0, row.length);
    return padded;
  }

  private static int occupiedCount(int[][] cells) {
    int occupied = 0;
    for (int[] row : cells) {
      for (int value : row) {
        if (value != 0) {
          occupied++;
        }
      }
    }
    return occupied;
  }
}
