package org.example.game2048javafx;

import java.time.LocalDateTime;

public record GameResult(
    long id,
    long userId,
    String username,
    int score,
    int maxTile,
    int boardSize,
    LocalDateTime playedAt) {}
