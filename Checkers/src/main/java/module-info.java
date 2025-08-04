module com.example.checkers {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;

    requires com.dlsc.formsfx;
    requires java.desktop;

    opens com.example.checkers to javafx.fxml;
    exports com.example.checkers;
}