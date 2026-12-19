package org.example.game2048javafx;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class GameBoard {
  private final int size;
  private final int[][] cells;
  private final Random random = new Random();
  private int score;

  GameBoard(int size) {
    Difficulty.fromBoardSize(size);
    this.size = size;
    cells = new int[size][size];
  }

  int size() {
    return size;
  }

  int[][] cells() {
    return cells;
  }

  int score() {
    return score;
  }

  void reset() {
    for (int[] row : cells) {
      java.util.Arrays.fill(row, 0);
    }
    score = 0;
  }

  void addRandomTile() {
    List<int[]> emptySpaces = new ArrayList<>();
    for (int row = 0; row < size; row++) {
      for (int col = 0; col < size; col++) {
        if (cells[row][col] == 0) {
          emptySpaces.add(new int[] {row, col});
        }
      }
    }

    if (!emptySpaces.isEmpty()) {
      int[] space = emptySpaces.get(random.nextInt(emptySpaces.size()));
      cells[space[0]][space[1]] = random.nextDouble() < 0.9 ? 2 : 4;
    }
  }

  boolean move(String direction) {
    if (direction == null
        || !(direction.equals("UP")
            || direction.equals("DOWN")
            || direction.equals("LEFT")
            || direction.equals("RIGHT"))) {
      return false;
    }

    boolean moved = false;
    for (int index = 0; index < size; index++) {
      int[] line = getLine(direction, index);
      int[] merged = mergeLine(line);
      if (!java.util.Arrays.equals(line, merged)) {
        moved = true;
      }
      setLine(direction, index, merged);
    }
    return moved;
  }

  boolean isGameOver() {
    for (int row = 0; row < size; row++) {
      for (int col = 0; col < size; col++) {
        if (cells[row][col] == 0) {
          return false;
        }
        if (row < size - 1 && cells[row][col] == cells[row + 1][col]) {
          return false;
        }
        if (col < size - 1 && cells[row][col] == cells[row][col + 1]) {
          return false;
        }
      }
    }
    return true;
  }

  int highestTile() {
    int highestTile = 0;
    for (int[] row : cells) {
      for (int tile : row) {
        highestTile = Math.max(highestTile, tile);
      }
    }
    return highestTile;
  }

  private int[] getLine(String direction, int index) {
    int[] line = new int[size];
    for (int offset = 0; offset < size; offset++) {
      switch (direction) {
        case "UP" -> line[offset] = cells[offset][index];
        case "DOWN" -> line[offset] = cells[size - 1 - offset][index];
        case "LEFT" -> line[offset] = cells[index][offset];
        case "RIGHT" -> line[offset] = cells[index][size - 1 - offset];
        default -> throw new IllegalArgumentException("Unsupported direction: " + direction);
      }
    }
    return line;
  }

  private void setLine(String direction, int index, int[] line) {
    for (int offset = 0; offset < size; offset++) {
      switch (direction) {
        case "UP" -> cells[offset][index] = line[offset];
        case "DOWN" -> cells[size - 1 - offset][index] = line[offset];
        case "LEFT" -> cells[index][offset] = line[offset];
        case "RIGHT" -> cells[index][size - 1 - offset] = line[offset];
        default -> throw new IllegalArgumentException("Unsupported direction: " + direction);
      }
    }
  }

  private int[] mergeLine(int[] line) {
    int[] merged = new int[size];
    boolean[] alreadyMerged = new boolean[size];
    int position = 0;

    for (int value : line) {
      if (value == 0) {
        continue;
      }
      if (position > 0
          && merged[position - 1] == value
          && !alreadyMerged[position - 1]) {
        merged[position - 1] *= 2;
        alreadyMerged[position - 1] = true;
        score += merged[position - 1];
      } else {
        merged[position++] = value;
      }
    }
    return merged;
  }
}
