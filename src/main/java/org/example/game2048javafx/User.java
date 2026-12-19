package org.example.game2048javafx;

import java.time.LocalDateTime;

public record User(long id, String username, LocalDateTime createdAt) {}
