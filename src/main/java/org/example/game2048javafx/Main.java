package org.example.game2048javafx;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.application.Application;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;

public class Main extends Application {
  private static final DateTimeFormatter DATE_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

  private Stage stage;
  private Database database;
  private UserRepository userRepository;
  private GameResultRepository resultRepository;
  private User currentUser;

  @Override
  public void start(Stage primaryStage) {
    stage = primaryStage;
    stage.setOnCloseRequest(
        event -> {
          if (database != null) {
            try {
              database.close();
            } catch (SQLException exception) {
              showError("Не удалось закрыть базу данных", exception);
            }
          }
        });

    try {
      database = new Database();
      userRepository = new UserRepository(database);
      resultRepository = new GameResultRepository(database);
      showLoginScene();
    } catch (SQLException exception) {
      showError("Не удалось открыть базу данных SQLite", exception);
    }
  }

  private void showLoginScene() {
    VBox page = createPage("2048");
    TextField usernameField = new TextField();
    usernameField.setPromptText("Имя пользователя");
    PasswordField passwordField = new PasswordField();
    passwordField.setPromptText("Пароль");
    Label status = new Label();
    status.setWrapText(true);

    Button loginButton =
        button(
            "Войти",
            () -> {
              try {
                Optional<User> user =
                    userRepository.authenticate(usernameField.getText(), passwordField.getText());
                if (user.isPresent()) {
                  currentUser = user.get();
                  showMainMenu();
                } else {
                  status.setText("Неверное имя пользователя или пароль.");
                }
              } catch (SQLException exception) {
                showError("Ошибка авторизации", exception);
              }
            });
    Button registerButton =
        button(
            "Создать аккаунт",
            () -> {
              try {
                currentUser =
                    userRepository.create(usernameField.getText(), passwordField.getText());
                showMainMenu();
              } catch (IllegalArgumentException exception) {
                status.setText(exception.getMessage());
              } catch (SQLException exception) {
                status.setText("Не удалось создать аккаунт: " + exception.getMessage());
              }
            });

    page.getChildren()
        .addAll(
            new Label("Войдите или создайте аккаунт"),
            usernameField,
            passwordField,
            loginButton,
            registerButton,
            status);
    showScene(page, "2048 — авторизация");
  }

  private void showMainMenu() {
    VBox page = createPage("2048");
    Label welcome = new Label("Добро пожаловать, " + currentUser.username() + "!");
    ComboBox<Difficulty> difficultyBox =
        new ComboBox<>(FXCollections.observableArrayList(Difficulty.values()));
    difficultyBox.setValue(Difficulty.MEDIUM);
    difficultyBox.setMaxWidth(Double.MAX_VALUE);

    page.getChildren()
        .addAll(
            welcome,
            new Label("Сложность"),
            difficultyBox,
            button("Начать игру", () -> showGameScene(difficultyBox.getValue())),
            button("Моя статистика", this::showStatisticsScene),
            button("Таблица рекордов", this::showLeaderboardScene),
            button("Учетная запись", this::showAccountScene),
            button("Правила игры", this::showInstructions),
            button(
                "Выйти из аккаунта",
                () -> {
                  currentUser = null;
                  showLoginScene();
                }));
    showScene(page, "2048 — главное меню");
  }

  private void showGameScene(Difficulty difficulty) {
    Game2048 game =
        new Game2048(
            difficulty.boardSize(),
            (score, maxTile) -> {
              try {
                resultRepository.create(
                    currentUser.id(), score, maxTile, difficulty.boardSize());
              } catch (SQLException exception) {
                showError("Не удалось сохранить результат игры", exception);
              }
            },
            this::showMainMenu);
    VBox gamePage = new VBox(10, game.getHeader(), game, game.getFooter());
    gamePage.setAlignment(Pos.CENTER);
    gamePage.setPadding(new Insets(16));
    gamePage.setStyle("-fx-background-color: #faf8ef;");
    VBox.setVgrow(game, Priority.ALWAYS);
    showScene(gamePage, "2048 — игра");
    game.startGame();
    game.requestFocus();
  }

  private void showStatisticsScene() {
    try {
      List<GameResult> games = resultRepository.findByUserId(currentUser.id());
      int bestScore = games.stream().mapToInt(GameResult::score).max().orElse(0);
      double averageScore =
          games.stream().mapToInt(GameResult::score).average().orElse(0);

      Map<String, Integer> scoresByDate = new HashMap<>();
      for (GameResult game : games) {
        scoresByDate.merge(game.playedAt().toLocalDate().toString(), game.score(), Integer::sum);
      }

      VBox page = createPage("Моя статистика");
      page.getChildren()
          .add(
              new Label(
                  String.format(
                      "Игр: %d    Лучший счет: %d    Средний счет: %.1f",
                      games.size(), bestScore, averageScore)));

      List<String> details = new ArrayList<>();
      if (!scoresByDate.isEmpty()) {
        details.add("Сумма очков за день:");
      }
      scoresByDate.keySet().stream()
          .sorted(Comparator.reverseOrder())
          .forEach(date -> details.add(date + " — " + scoresByDate.get(date) + " очков"));
      if (!games.isEmpty()) {
        details.add("История игр:");
      }
      for (GameResult game : games) {
        details.add(
            game.playedAt().format(DATE_FORMAT)
                + "  —  "
                + game.score()
                + " очков, плитка "
                + game.maxTile()
                + ", "
                + Difficulty.fromBoardSize(game.boardSize()));
      }
      ListView<String> detailsList = new ListView<>(FXCollections.observableArrayList(details));
      detailsList.setPlaceholder(new Label("Пока нет завершенных игр."));
      VBox.setVgrow(detailsList, Priority.ALWAYS);
      page.getChildren().add(detailsList);
      page.getChildren().add(button("Назад в меню", this::showMainMenu));
      showScene(page, "2048 — статистика");
    } catch (SQLException exception) {
      showError("Не удалось загрузить статистику", exception);
    }
  }

  private void showLeaderboardScene() {
    VBox page = createPage("Таблица рекордов");
    TextField usernameFilter = new TextField();
    usernameFilter.setPromptText("Поиск по имени");
    TextField minimumScore = new TextField();
    minimumScore.setPromptText("Мин. счет");
    minimumScore.setPrefWidth(100);

    ComboBox<ResultSort> sortBox = new ComboBox<>();
    sortBox.getItems().setAll(ResultSort.SCORE_DESC, ResultSort.SCORE_ASC, ResultSort.DATE_DESC);
    sortBox.setValue(ResultSort.SCORE_DESC);
    sortBox.setCellFactory(
        list ->
            new javafx.scene.control.ListCell<>() {
              @Override
              protected void updateItem(ResultSort item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : sortLabel(item));
              }
            });
    sortBox.setButtonCell(
        new javafx.scene.control.ListCell<>() {
          @Override
          protected void updateItem(ResultSort item, boolean empty) {
            super.updateItem(item, empty);
            setText(empty || item == null ? null : sortLabel(item));
          }
        });

    ComboBox<Difficulty> boardSizeBox = new ComboBox<>();
    boardSizeBox.getItems().setAll(Difficulty.values());
    boardSizeBox.setPromptText("Все уровни");
    boardSizeBox.setPrefWidth(160);
    boardSizeBox.setButtonCell(
        new javafx.scene.control.ListCell<>() {
          @Override
          protected void updateItem(Difficulty item, boolean empty) {
            super.updateItem(item, empty);
            setText(empty || item == null ? "Все уровни" : item.toString());
          }
        });

    TableView<GameResult> table = new TableView<>();
    table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    table.getColumns()
        .setAll(
            List.of(
            textColumn("Игрок", GameResult::username),
            numberColumn("Очки", GameResult::score),
            numberColumn("Плитка", GameResult::maxTile),
            textColumn(
                "Сложность",
                game -> Difficulty.fromBoardSize(game.boardSize()).toString()),
            textColumn("Дата", game -> game.playedAt().format(DATE_FORMAT))));
    VBox.setVgrow(table, Priority.ALWAYS);

    Label status = new Label();
    Button searchButton =
        button(
            "Найти",
            () -> refreshLeaderboard(
                table, usernameFilter, minimumScore, sortBox, boardSizeBox, status));
    HBox searchFilters = new HBox(8, usernameFilter, minimumScore, sortBox, searchButton);
    searchFilters.setAlignment(Pos.CENTER);
    HBox difficultyFilter = new HBox(8, new Label("Сложность:"), boardSizeBox);
    difficultyFilter.setAlignment(Pos.CENTER);
    VBox filters = new VBox(8, searchFilters, difficultyFilter);

    Button editButton =
        button(
            "Изменить свой результат",
            () -> editSelectedResult(
                table, usernameFilter, minimumScore, sortBox, boardSizeBox, status));
    Button deleteButton =
        button(
            "Удалить свой результат",
            () -> deleteSelectedResult(
                table, usernameFilter, minimumScore, sortBox, boardSizeBox, status));
    editButton.setDisable(true);
    deleteButton.setDisable(true);
    table.getSelectionModel()
        .selectedItemProperty()
        .addListener(
            (observable, previous, selected) -> {
              boolean editable = selected != null && selected.userId() == currentUser.id();
              editButton.setDisable(!editable);
              deleteButton.setDisable(!editable);
            });

    page.getChildren()
        .addAll(filters, status, table, new HBox(8, editButton, deleteButton),
            button("Назад в меню", this::showMainMenu));
    usernameFilter.setOnAction(event -> searchButton.fire());
    minimumScore.setOnAction(event -> searchButton.fire());
    boardSizeBox.setOnAction(event -> searchButton.fire());
    sortBox.setOnAction(event -> searchButton.fire());
    refreshLeaderboard(table, usernameFilter, minimumScore, sortBox, boardSizeBox, status);
    showScene(page, "2048 — рекорды");
  }

  private void refreshLeaderboard(
      TableView<GameResult> table,
      TextField usernameFilter,
      TextField minimumScore,
      ComboBox<ResultSort> sortBox,
      ComboBox<Difficulty> boardSizeBox,
      Label status) {
    try {
      String minScoreText = minimumScore.getText().trim();
      Integer minScore = minScoreText.isEmpty() ? null : Integer.valueOf(minScoreText);
      table.setItems(
          FXCollections.observableArrayList(
              resultRepository.search(
                  usernameFilter.getText(),
                  minScore,
                  sortBox.getValue(),
                  boardSizeBox.getValue() == null
                      ? null
                      : boardSizeBox.getValue().boardSize())));
      status.setText("");
    } catch (IllegalArgumentException exception) {
      status.setText("Минимальный счет должен быть неотрицательным целым числом.");
    } catch (SQLException exception) {
      showError("Не удалось загрузить таблицу рекордов", exception);
    }
  }

  private void editSelectedResult(
      TableView<GameResult> table,
      TextField usernameFilter,
      TextField minimumScore,
      ComboBox<ResultSort> sortBox,
      ComboBox<Difficulty> boardSizeBox,
      Label status) {
    GameResult selected = table.getSelectionModel().getSelectedItem();
    if (selected == null || selected.userId() != currentUser.id()) {
      return;
    }
    TextInputDialog scoreDialog = new TextInputDialog(Integer.toString(selected.score()));
    scoreDialog.setTitle("Изменение результата");
    scoreDialog.setHeaderText("Введите новый счет");
    Optional<String> scoreText = scoreDialog.showAndWait();
    if (scoreText.isEmpty()) {
      return;
    }
    TextInputDialog tileDialog = new TextInputDialog(Integer.toString(selected.maxTile()));
    tileDialog.setTitle("Изменение результата");
    tileDialog.setHeaderText("Введите максимальную плитку");
    Optional<String> tileText = tileDialog.showAndWait();
    if (tileText.isEmpty()) {
      return;
    }
    try {
      if (resultRepository.update(
          selected.id(), Integer.parseInt(scoreText.get()), Integer.parseInt(tileText.get()))) {
        refreshLeaderboard(table, usernameFilter, minimumScore, sortBox, boardSizeBox, status);
      }
    } catch (IllegalArgumentException exception) {
      showError("Счет и максимальная плитка должны быть неотрицательными числами", exception);
    } catch (SQLException exception) {
      showError("Не удалось изменить результат", exception);
    }
  }

  private void deleteSelectedResult(
      TableView<GameResult> table,
      TextField usernameFilter,
      TextField minimumScore,
      ComboBox<ResultSort> sortBox,
      ComboBox<Difficulty> boardSizeBox,
      Label status) {
    GameResult selected = table.getSelectionModel().getSelectedItem();
    if (selected == null || selected.userId() != currentUser.id()) {
      return;
    }
    Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
    confirmation.setTitle("Удаление результата");
    confirmation.setHeaderText("Удалить выбранный результат?");
    if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
      return;
    }
    try {
      resultRepository.delete(selected.id());
      refreshLeaderboard(table, usernameFilter, minimumScore, sortBox, boardSizeBox, status);
    } catch (SQLException exception) {
      showError("Не удалось удалить результат", exception);
    }
  }

  private void showAccountScene() {
    VBox page = createPage("Учетная запись");
    TextField usernameField = new TextField(currentUser.username());
    usernameField.setPromptText("Новое имя пользователя");
    PasswordField passwordField = new PasswordField();
    passwordField.setPromptText("Новый пароль (не менее 8 символов)");
    Label status = new Label();
    status.setWrapText(true);

    page.getChildren()
        .addAll(
            new Label("Имя пользователя"),
            usernameField,
            button(
                "Сохранить имя",
                () -> {
                  try {
                    if (userRepository.updateUsername(currentUser.id(), usernameField.getText())) {
                      currentUser = userRepository.findById(currentUser.id()).orElseThrow();
                      status.setText("Имя пользователя обновлено.");
                    }
                  } catch (IllegalArgumentException exception) {
                    status.setText(exception.getMessage());
                  } catch (SQLException exception) {
                    showError("Не удалось изменить имя пользователя", exception);
                  }
                }),
            new Label("Новый пароль"),
            passwordField,
            button(
                "Сохранить пароль",
                () -> {
                  try {
                    if (userRepository.updatePassword(currentUser.id(), passwordField.getText())) {
                      passwordField.clear();
                      status.setText("Пароль обновлен.");
                    }
                  } catch (IllegalArgumentException exception) {
                    status.setText(exception.getMessage());
                  } catch (SQLException exception) {
                    showError("Не удалось изменить пароль", exception);
                  }
                }),
            status,
            button(
                "Удалить аккаунт",
                () -> {
                  Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
                  confirmation.setTitle("Удаление аккаунта");
                  confirmation.setHeaderText(
                      "Удалить аккаунт и все связанные игровые результаты?");
                  if (confirmation.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                    try {
                      userRepository.delete(currentUser.id());
                      currentUser = null;
                      showLoginScene();
                    } catch (SQLException exception) {
                      showError("Не удалось удалить аккаунт", exception);
                    }
                  }
                }),
            button("Назад в меню", this::showMainMenu));
    showScene(page, "2048 — учетная запись");
  }

  private void showInstructions() {
    Alert instructions = new Alert(Alert.AlertType.INFORMATION);
    instructions.setTitle("Правила игры");
    instructions.setHeaderText("Как играть в 2048");
    instructions.setContentText(
        "Перемещайте плитки стрелками. Одинаковые числа объединяются в одну плитку. "
            + "После каждого успешного хода появляется новая плитка. "
            + "Цель — получить плитку 2048; игра завершается, когда ходов больше нет.");
    instructions.showAndWait();
  }

  private VBox createPage(String title) {
    VBox page = new VBox(14);
    page.setAlignment(Pos.CENTER);
    page.setPadding(new Insets(24));
    page.setStyle("-fx-background-color: #faf8ef;");
    Label heading = new Label(title);
    heading.setFont(Font.font("Poppins", 30));
    heading.setStyle("-fx-text-fill: #776e65; -fx-font-weight: bold;");
    page.getChildren().add(heading);
    return page;
  }

  private Button button(String text, Runnable action) {
    Button button = new Button(text);
    button.setMaxWidth(Double.MAX_VALUE);
    button.setStyle(
        "-fx-padding: 10 16; -fx-background-color: #8f7a66; -fx-text-fill: white; "
            + "-fx-background-radius: 10; -fx-font-size: 15px;");
    button.setOnAction(event -> action.run());
    return button;
  }

  private void showScene(Parent root, String title) {
    Scene scene = new Scene(root, 650, 720);
    var stylesheet = getClass().getResource("/org/example/game2048javafx/styles.css");
    if (stylesheet != null) {
      scene.getStylesheets().add(stylesheet.toExternalForm());
    }
    stage.setScene(scene);
    stage.setTitle(title);
    stage.show();
  }

  private void showError(String title, Exception exception) {
    Alert alert = new Alert(Alert.AlertType.ERROR);
    alert.setTitle(title);
    alert.setHeaderText(title);
    alert.setContentText(exception.getMessage());
    alert.showAndWait();
  }

  private static String sortLabel(ResultSort sort) {
    return switch (sort) {
      case SCORE_DESC -> "Сначала высокий счет";
      case SCORE_ASC -> "Сначала низкий счет";
      case DATE_DESC -> "Сначала новые";
    };
  }

  private static TableColumn<GameResult, String> textColumn(
      String title, java.util.function.Function<GameResult, String> value) {
    TableColumn<GameResult, String> column = new TableColumn<>(title);
    column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
    return column;
  }

  private static TableColumn<GameResult, Number> numberColumn(
      String title, java.util.function.ToIntFunction<GameResult> value) {
    TableColumn<GameResult, Number> column = new TableColumn<>(title);
    column.setCellValueFactory(
        cell -> new ReadOnlyObjectWrapper<>(value.applyAsInt(cell.getValue())));
    return column;
  }

  public static void main(String[] args) {
    launch(args);
  }
}
