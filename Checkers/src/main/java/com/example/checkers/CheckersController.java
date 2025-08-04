package com.example.checkers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Background;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.AudioClip;
import javafx.stage.Stage;

import java.awt.Point;
import java.io.IOException;
import java.util.*;

public class CheckersController {

    @FXML
    private GridPane boardGrid;

    private final int SIZE = 8;
    private Button[][] buttons = new Button[SIZE][SIZE];
    private Map<Point, String> board = new HashMap<>();
    private Map<Point, List<Point>> moveGraph = new HashMap<>();
    private Deque<Move> undoStack = new LinkedList<>();
    private Deque<Move> redoStack = new LinkedList<>();

    private int selectedRow = -1, selectedCol = -1;
    private boolean isRedTurn = true;

    @FXML
    public void initialize() {
        Main.stopBackGroundMusic();
        Main.playBackgroundMusic("/Sounds/backsound-play.mp3");
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                Button btn = new Button();
                btn.setPrefSize(100, 100);
                btn.setStyle((row + col) % 2 == 0 ? "-fx-background-color: #682525;" : "-fx-background-color: WHITE;");

                int r = row, c = col;
                btn.setOnAction(e -> handleClick(r, c));
                buttons[row][col] = btn;
                boardGrid.add(btn, col, row);

                if ((row + col) % 2 != 0 && row < 3) {
                    board.put(new Point(row, col), "R");
                    setPieceGraphic(btn, "R");
                } else if ((row + col) % 2 != 0 && row > 4) {
                    board.put(new Point(row, col), "B");
                    setPieceGraphic(btn, "B");
                }
            }
        }
        SwitchTurnIcon();
    }

    private void handleClick(int row, int col) {
        Point p = new Point(row, col);
        String piece = board.getOrDefault(p, "");

        if (selectedRow == -1 && selectedCol == -1) {
            if (!piece.isEmpty() && ((isRedTurn && piece.startsWith("B")) || (!isRedTurn && piece.startsWith("R")))) {
                selectedRow = row;
                selectedCol = col;
                buttons[row][col].setStyle("-fx-background-color: green;");
                buildGraph(p, piece);
                highlightMoves(p);
            }
        } else {
            Point from = new Point(selectedRow, selectedCol);
            Point to = new Point(row, col);
            if (moveGraph.getOrDefault(from, new ArrayList<>()).contains(to)) {
                movePiece(from, to);
                resetColors();
                selectedRow = -1;
                selectedCol = -1;
                isRedTurn = !isRedTurn;
                checkWinner();
            } else {
                resetColors();
                selectedRow = -1;
                selectedCol = -1;
            }
        }

        SwitchTurnIcon();
    }

    private void buildGraph(Point from, String piece) {
        moveGraph.clear();
        List<Point> moves = new ArrayList<>();

        int[][] directions;
        if (piece.equals("RK") || piece.equals("BK")) {
            directions = new int[][]{{1, -1}, {1, 1}, {-1, -1}, {-1, 1}, {2, -2}, {2, 2}, {-2, -2}, {-2, 2}};
        } else {
            int dir = piece.startsWith("R") ? 1 : -1;
            directions = new int[][]{{dir, -1}, {dir, 1}, {2 * dir, -2}, {2 * dir, 2}};
        }

        for (int[] d : directions) {
            int newRow = from.x + d[0];
            int newCol = from.y + d[1];
            Point to = new Point(newRow, newCol);

            if (!isInBounds(newRow, newCol) || board.containsKey(to)) continue;

            if (Math.abs(d[0]) == 1) {
                moves.add(to);
            } else {
                Point mid = new Point(from.x + d[0] / 2, from.y + d[1] / 2);
                String midPiece = board.get(mid);
                if (midPiece != null && !midPiece.startsWith(piece.substring(0, 1))) {
                    moves.add(to);
                }
            }
        }

        moveGraph.put(from, moves);
    }

    private void highlightMoves(Point from) {
        for (Point move : moveGraph.getOrDefault(from, new ArrayList<>())) {
            buttons[move.x][move.y].setStyle("-fx-background-color: yellow;");
        }
    }

    @FXML
    private GridPane gridBlackCaptured;

    @FXML
    private GridPane gridRedCaptured;

    private final int MAX_COLS = 2; // jumlah kolom per baris
    private int redCapturedCount = 0; // hitung jumlah bidak yang dimakan
    private int blackCapturedCount = 0;

    private void movePiece(Point from, Point to) {
        String movingPiece = board.remove(from);
        String originalPiece = movingPiece; // simpan sebelum promosi ke king
        setPieceGraphic(buttons[from.x][from.y], null);

        String capturedPiece = null;
        Point capturedAt = null;
        ImageView capturedView = null;
        Integer capturedRow = null, capturedCol = null;

        if (Math.abs(to.x - from.x) == 2) {
            int midRow = (from.x + to.x) / 2;
            int midCol = (from.y + to.y) / 2;
            capturedAt = new Point(midRow, midCol);
            capturedPiece = board.remove(capturedAt);
            setPieceGraphic(buttons[midRow][midCol], null);

            playSound("/Sounds/Captured_Piece.wav");

            // Tambahkan ke VBox tampilan bidak yang dimakan
            if (capturedPiece != null) {
                capturedView = getPieceImageView(capturedPiece, 150.0);

                if (capturedPiece.startsWith("R")) {
                    capturedRow = redCapturedCount / MAX_COLS;
                    capturedCol = redCapturedCount % MAX_COLS;
                    gridRedCaptured.add(capturedView, capturedCol, capturedRow);
                    redCapturedCount++;
                } else {
                    capturedRow = blackCapturedCount / MAX_COLS;
                    capturedCol = blackCapturedCount % MAX_COLS;
                    gridBlackCaptured.add(capturedView, capturedCol, capturedRow);
                    blackCapturedCount++;
                }
            }
        }

        if (movingPiece.equals("R") && to.x == SIZE - 1) {
            movingPiece = "RK";
            playSound("/Sounds/change_to_king.wav");
        } else if (movingPiece.equals("B") && to.x == 0) {
            movingPiece = "BK";
            playSound("/Sounds/change_to_king.wav");
        }

        board.put(to, movingPiece);
        setPieceGraphic(buttons[to.x][to.y], movingPiece);

        // Suara bidak bergerak
        playSound("/Sounds/move_piece.wav");

        undoStack.push(new Move(from, to, originalPiece, movingPiece, capturedPiece, capturedAt, capturedView, capturedRow, capturedCol));
        redoStack.clear();
    }

    private void resetColors() {
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                buttons[row][col].setStyle((row + col) % 2 == 0 ? "-fx-background-color: #682525;" : "-fx-background-color: WHITE;");
            }
        }
    }

    @FXML
    private Label lblPlayerWin;

    @FXML
    private AnchorPane apWinTheGane;

    private void checkWinner() {
        boolean red = false, black = false;
        for (String piece : board.values()) {
            if (piece.startsWith("R")) red = true;
            if (piece.startsWith("B")) black = true;
        }
        if (!red || !black) {
            String winner = red ? "Player 2" : "Player 1";
            lblPlayerWin.setText(winner);
            apWinTheGane.setVisible(true);
        }
    }

    private boolean isInBounds(int row, int col) {
        return row >= 0 && row < SIZE && col >= 0 && col < SIZE;
    }

    private String pieceBeforeKing(String piece) {
        return piece.equals("RK") ? "R" : piece.equals("BK") ? "B" : piece;
    }

    private void setPieceGraphic(Button button, String piece) {
        if (piece == null || piece.isEmpty()) {
            button.setGraphic(null);
            return;
        }

        String imageFile = switch (piece) {
            case "R" -> "red_piece.png";
            case "RK" -> "red_king.png";
            case "B" -> "black_piece.png";
            case "BK" -> "black_king.png";
            default -> null;
        };

        if (imageFile != null) {
            Image image = new Image(getClass().getResourceAsStream("/images/" + imageFile));
            ImageView iv = new ImageView(image);

            iv.setPreserveRatio(true);
            iv.setFitWidth(80); // Ukuran proporsional
            iv.setFitHeight(80);

            button.setGraphic(iv);
            button.setText("");

            // Tambahkan style untuk center alignment
            button.setStyle(button.getStyle() +
                    "-fx-alignment: center;" +
                    "-fx-padding: 0;" +            // hilangkan padding default
                    "-fx-background-insets: 0;" +  // biar gak ada jarak
                    "-fx-background-radius: 0;"    // biar gak rounded otomatis
            );
        } else {
            button.setGraphic(null);
        }
    }

    private ImageView getPieceImageView(String piece, Double size) {
        String imageFile = switch (piece) {
            case "R" -> "red_piece.png";
            case "RK" -> "red_king.png";
            case "B" -> "black_piece.png";
            case "BK" -> "black_king.png";
            default -> null;
        };

        if (imageFile != null) {
            Image image = new Image(getClass().getResourceAsStream("/images/" + imageFile));
            ImageView iv = new ImageView(image);
            iv.setPreserveRatio(true);
            iv.setFitWidth(size); // Ukuran proporsional
            iv.setFitHeight(size);
            return iv;
        }
        return new ImageView(); // kosong jika tidak valid
    }

    @FXML
    public void undoMove() {
        if (undoStack.isEmpty()) return;

        Move move = undoStack.pop();
        redoStack.push(move);

        board.remove(move.to);
        setPieceGraphic(buttons[move.to.x][move.to.y], null);

        board.put(move.from, move.pieceBefore);
        setPieceGraphic(buttons[move.from.x][move.from.y], move.pieceBefore);

        if (move.capturedPiece != null && move.capturedAt != null) {
            board.put(move.capturedAt, move.capturedPiece);
            setPieceGraphic(buttons[move.capturedAt.x][move.capturedAt.y], move.capturedPiece);

            if (move.capturedView != null && move.capturedRow != null && move.capturedCol != null) {
                if (move.capturedPiece.startsWith("R")) {
                    gridRedCaptured.getChildren().remove(move.capturedView);
                    redCapturedCount--;
                } else {
                    gridBlackCaptured.getChildren().remove(move.capturedView);
                    blackCapturedCount--;
                }
            }
        }

        isRedTurn = !isRedTurn;

        SwitchTurnIcon();
    }

    @FXML
    public void redoMove() {
        if (redoStack.isEmpty()) return;

        Move move = redoStack.pop();
        undoStack.push(move);

        board.remove(move.from);
        setPieceGraphic(buttons[move.from.x][move.from.y], null);

        if (move.capturedAt != null) {
            board.remove(move.capturedAt);
            setPieceGraphic(buttons[move.capturedAt.x][move.capturedAt.y], null);

            if (move.capturedView != null && move.capturedRow != null && move.capturedCol != null) {
                if (move.capturedPiece.startsWith("R")) {
                    gridRedCaptured.add(move.capturedView, move.capturedCol, move.capturedRow);
                    redCapturedCount++;
                } else {
                    gridBlackCaptured.add(move.capturedView, move.capturedCol, move.capturedRow);
                    blackCapturedCount++;
                }
            }
        }

        board.put(move.to, move.pieceAfter);
        setPieceGraphic(buttons[move.to.x][move.to.y], move.pieceAfter);

        isRedTurn = !isRedTurn;

        SwitchTurnIcon();
    }

    @FXML
    public void restartGame() {
        boardGrid.getChildren().clear();
        board.clear();
        moveGraph.clear();
        undoStack.clear();
        redoStack.clear();
        selectedRow = -1;
        selectedCol = -1;
        isRedTurn = true;
        gridBlackCaptured.getChildren().clear();
        gridRedCaptured.getChildren().clear();
        apWinTheGane.setVisible(false);
        initialize();
    }

    @FXML
    private ImageView imvPlayer1Turn;

    @FXML
    private ImageView imvPlayer2Turn;

    @FXML
    private Button btnHome;

    public void SwitchTurnIcon(){
        if(isRedTurn){
            imvPlayer1Turn.setVisible(true);
            imvPlayer2Turn.setVisible(false);
        }
        else {
            imvPlayer1Turn.setVisible(false);
            imvPlayer2Turn.setVisible(true);
        }
    }

    @FXML
    public void BackToMainMenu() throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("Start.fxml"));
        Parent root = fxmlLoader.load();

        Stage stage = (Stage) btnHome.getScene().getWindow();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.setFullScreen(true);
        stage.show();

        Main.stopBackGroundMusic();

        Main.playBackgroundMusic("/Sounds/backsound-start.mp3");
    }

    private void playSound(String pathSound) {
        try {
            AudioClip clip = new AudioClip(getClass().getResource(pathSound).toExternalForm());
            clip.play();
        } catch (Exception e) {
            System.out.println("Gagal memutar suara: " + e.getMessage());
        }
    }

    private static class Move {
        Point from, to;
        String pieceBefore;   // status bidak sebelum langkah (misal "R" atau "B")
        String pieceAfter;    // status bidak sesudah langkah (misal "RK" atau "BK")
        String piece;
        String capturedPiece;
        Point capturedAt;
        ImageView capturedView;
        Integer capturedRow;
        Integer capturedCol;

        public Move(Point from, Point to, String pieceBefore, String pieceAfter, String capturedPiece,
                    Point capturedAt, ImageView capturedView, Integer capturedRow, Integer capturedCol) {
            this.from = from;
            this.to = to;
            this.pieceBefore = pieceBefore;
            this.pieceAfter = pieceAfter;
            this.capturedPiece = capturedPiece;
            this.capturedAt = capturedAt;
            this.capturedView = capturedView;
            this.capturedRow = capturedRow;
            this.capturedCol = capturedCol;
        }
    }
}