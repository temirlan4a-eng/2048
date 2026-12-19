package org.example.game2048javafx;

public enum Difficulty {
  EASY("Easy (3x3)", 3),
  MEDIUM("Medium (4x4)", 4),
  HARD("Hard (5x5)", 5);

  private final String label;
  private final int boardSize;

  Difficulty(String label, int boardSize) {
    this.label = label;
    this.boardSize = boardSize;
  }

  public int boardSize() {
    return boardSize;
  }

  public static Difficulty fromBoardSize(int boardSize) {
    for (Difficulty difficulty : values()) {
      if (difficulty.boardSize == boardSize) {
        return difficulty;
      }
    }
    throw new IllegalArgumentException("Unsupported board size: " + boardSize);
  }

  @Override
  public String toString() {
    return label;
  }
}
