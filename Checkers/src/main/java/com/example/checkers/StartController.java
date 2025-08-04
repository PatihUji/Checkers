package com.example.checkers;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;

public class StartController {
    @FXML
    private Button btnStart;

    @FXML
    private AnchorPane apCredit;

    @FXML
    protected void onBtnExitClick() {
        Platform.exit();
        System.exit(0);
    }

    @FXML
    protected void onBtnStartClick() throws IOException {
        Main.stopBackGroundMusic();
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("CheckersBoard.fxml"));
        Parent root = fxmlLoader.load();

        Stage stage = (Stage) btnStart.getScene().getWindow();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.setFullScreen(true);
        stage.show();
    }

    @FXML
    protected void onBtnCreditClick() {
        apCredit.setVisible(true);
    }

    @FXML
    protected void onApCreditClicked() {
        apCredit.setVisible(false);
    }
}