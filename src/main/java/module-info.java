module org.example.game2048javafx {
  requires transitive javafx.controls;
  requires javafx.fxml;
  requires transitive java.sql;
  requires org.xerial.sqlitejdbc;


  opens org.example.game2048javafx to javafx.fxml;
  exports org.example.game2048javafx;
}