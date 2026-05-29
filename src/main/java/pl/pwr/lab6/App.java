package pl.pwr.lab6;


import javafx.application.Application;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class App extends Application {

    private ImageView originalImageView;
    private ImageView editedImageView;

    private BufferedImage originalImage;
    private BufferedImage currentImage;

    private ComboBox<String> operationComboBox;
    private Button executeButton;
    private Button saveButton;
    private Button scaleButton;
    private Button rotateLeftButton;
    private Button rotateRightButton;

    private Label messageLabel;

    private boolean operationDone = false;

    @Override
    public void start(Stage stage) {
        Label titleLabel = new Label("Edytor obrazów - Laboratorium 6");
        titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        Image logoImage = new Image(getClass().getResourceAsStream("/images/logo.png"));

        ImageView logoImageView = new ImageView(logoImage);
        logoImageView.setFitHeight(80);
        logoImageView.setPreserveRatio(true);
        logoImageView.setSmooth(true);

        HBox header = new HBox(20, logoImageView, titleLabel);
        header.setAlignment(Pos.CENTER);
        header.setPadding(new Insets(10));

        Label welcomeLabel = new Label("Witaj w aplikacji do obróbki obrazów JPG.");
        welcomeLabel.setStyle("-fx-font-size: 16px;");

        Button loadButton = new Button("Wczytaj JPG");
        loadButton.setOnAction(e -> loadImage(stage));

        saveButton = new Button("Zapisz obraz");
        saveButton.setDisable(true);
        saveButton.setOnAction(e -> showSaveDialog());

        operationComboBox = new ComboBox<>();
        operationComboBox.getItems().addAll("Negatyw", "Progowanie", "Konturowanie");
        operationComboBox.setPromptText("Wybierz operację");

        executeButton = new Button("Wykonaj");
        executeButton.setDisable(true);
        executeButton.setOnAction(e -> executeSelectedOperation());

        scaleButton = new Button("Skaluj");
        scaleButton.setDisable(true);
        scaleButton.setOnAction(e -> showScaleDialog());

        rotateLeftButton = new Button("⟲ 90°");
        rotateLeftButton.setDisable(true);
        rotateLeftButton.setOnAction(e -> rotateLeft());

        rotateRightButton = new Button("⟳ 90°");
        rotateRightButton.setDisable(true);
        rotateRightButton.setOnAction(e -> rotateRight());

        HBox controls = new HBox(10,
                loadButton,
                operationComboBox,
                executeButton,
                scaleButton,
                rotateLeftButton,
                rotateRightButton,
                saveButton
        );
        controls.setAlignment(Pos.CENTER);
        controls.setPadding(new Insets(10));

        originalImageView = new ImageView();
        originalImageView.setFitWidth(420);
        originalImageView.setFitHeight(360);
        originalImageView.setPreserveRatio(true);

        editedImageView = new ImageView();
        editedImageView.setFitWidth(420);
        editedImageView.setFitHeight(360);
        editedImageView.setPreserveRatio(true);

        VBox originalBox = new VBox(10, new Label("Obraz oryginalny"), originalImageView);
        originalBox.setAlignment(Pos.CENTER);

        VBox editedBox = new VBox(10, new Label("Obraz po zmianach"), editedImageView);
        editedBox.setAlignment(Pos.CENTER);

        HBox imagesBox = new HBox(20, originalBox, editedBox);
        imagesBox.setAlignment(Pos.CENTER);
        imagesBox.setPadding(new Insets(15));

        messageLabel = new Label("");
        messageLabel.setStyle("-fx-font-size: 14px;");

        Label footerLabel = new Label("Autor: Franciszek Jeziorowski");
        footerLabel.setStyle("-fx-font-size: 12px;");

        VBox root = new VBox(10, header, welcomeLabel, controls, imagesBox, messageLabel, footerLabel);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(10));

        Scene scene = new Scene(root, 1000, 650);

        stage.setTitle("Edytor obrazów JavaFX");
        stage.setScene(scene);
        stage.show();
    }

    private void loadImage(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Wybierz obraz JPG");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Pliki JPG", "*.jpg", "*.jpeg")
        );

        File file = fileChooser.showOpenDialog(stage);

        if (file == null) {
            return;
        }

        String fileName = file.getName().toLowerCase();

        if (!fileName.endsWith(".jpg") && !fileName.endsWith(".jpeg")) {
            showMessage("Niedozwolony format pliku", "error");
            return;
        }

        try {
            originalImage = ImageIO.read(file);

            if (originalImage == null) {
                showMessage("Nie udało się załadować pliku", "error");
                return;
            }

            currentImage = copyImage(originalImage);
            operationDone = false;

            originalImageView.setImage(SwingFXUtils.toFXImage(originalImage, null));
            editedImageView.setImage(SwingFXUtils.toFXImage(currentImage, null));

            enableButtons();

            showMessage("Pomyślnie załadowano plik", "success");

        } catch (IOException e) {
            showMessage("Nie udało się załadować pliku", "error");
        }
    }

    private void enableButtons() {
        executeButton.setDisable(false);
        saveButton.setDisable(false);
        scaleButton.setDisable(false);
        rotateLeftButton.setDisable(false);
        rotateRightButton.setDisable(false);
    }

    private void executeSelectedOperation() {
        if (currentImage == null) {
            showMessage("Najpierw wczytaj obraz", "error");
            return;
        }

        String operation = operationComboBox.getValue();

        if (operation == null) {
            showMessage("Nie wybrano operacji do wykonania", "warning");
            return;
        }

        switch (operation) {
            case "Negatyw" -> applyNegative();
            case "Progowanie" -> showThresholdDialog();
            case "Konturowanie" -> applyContour();
        }
    }

    private void applyNegative() {
        try {
            BufferedImage result = new BufferedImage(
                    currentImage.getWidth(),
                    currentImage.getHeight(),
                    BufferedImage.TYPE_INT_RGB
            );

            for (int y = 0; y < currentImage.getHeight(); y++) {
                for (int x = 0; x < currentImage.getWidth(); x++) {
                    int rgb = currentImage.getRGB(x, y);

                    int r = 255 - ((rgb >> 16) & 0xff);
                    int g = 255 - ((rgb >> 8) & 0xff);
                    int b = 255 - (rgb & 0xff);

                    int newRgb = (r << 16) | (g << 8) | b;
                    result.setRGB(x, y, newRgb);
                }
            }

            currentImage = result;
            operationDone = true;
            refreshEditedImage();
            showMessage("Negatyw został wygenerowany pomyślnie!", "success");

        } catch (Exception e) {
            showMessage("Nie udało się wykonać negatywu.", "error");
        }
    }

    private void showThresholdDialog() {
        Dialog<Integer> dialog = new Dialog<>();
        dialog.setTitle("Progowanie");

        ButtonType executeButtonType = new ButtonType("Wykonaj progowanie", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(executeButtonType, ButtonType.CANCEL);

        TextField thresholdField = new TextField();
        thresholdField.setPromptText("0 - 255");

        VBox box = new VBox(10,
                new Label("Podaj próg z zakresu 0-255:"),
                thresholdField
        );
        box.setPadding(new Insets(10));

        dialog.getDialogPane().setContent(box);

        dialog.setResultConverter(button -> {
            if (button == executeButtonType) {
                try {
                    int value = Integer.parseInt(thresholdField.getText());

                    if (value < 0 || value > 255) {
                        showMessage("Próg musi być z zakresu 0-255", "error");
                        return null;
                    }

                    return value;

                } catch (NumberFormatException e) {
                    showMessage("Podaj poprawną liczbę", "error");
                    return null;
                }
            }

            return null;
        });

        dialog.showAndWait().ifPresent(this::applyThreshold);
    }

    private void applyThreshold(int threshold) {
        try {
            BufferedImage result = new BufferedImage(
                    currentImage.getWidth(),
                    currentImage.getHeight(),
                    BufferedImage.TYPE_INT_RGB
            );

            for (int y = 0; y < currentImage.getHeight(); y++) {
                for (int x = 0; x < currentImage.getWidth(); x++) {
                    int rgb = currentImage.getRGB(x, y);

                    int r = (rgb >> 16) & 0xff;
                    int g = (rgb >> 8) & 0xff;
                    int b = rgb & 0xff;

                    int gray = (r + g + b) / 3;
                    int value = gray >= threshold ? 255 : 0;

                    int newRgb = (value << 16) | (value << 8) | value;
                    result.setRGB(x, y, newRgb);
                }
            }

            currentImage = result;
            operationDone = true;
            refreshEditedImage();
            showMessage("Progowanie zostało przeprowadzone pomyślnie!", "success");

        } catch (Exception e) {
            showMessage("Nie udało się wykonać progowania.", "error");
        }
    }

    private void applyContour() {
        try {
            int width = currentImage.getWidth();
            int height = currentImage.getHeight();

            BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

            int[][] gray = new int[height][width];

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int rgb = currentImage.getRGB(x, y);

                    int r = (rgb >> 16) & 0xff;
                    int g = (rgb >> 8) & 0xff;
                    int b = rgb & 0xff;

                    gray[y][x] = (r + g + b) / 3;
                }
            }

            int[][] gx = {
                    {-1, 0, 1},
                    {-2, 0, 2},
                    {-1, 0, 1}
            };

            int[][] gy = {
                    {-1, -2, -1},
                    {0, 0, 0},
                    {1, 2, 1}
            };

            for (int y = 1; y < height - 1; y++) {
                for (int x = 1; x < width - 1; x++) {
                    int sumX = 0;
                    int sumY = 0;

                    for (int ky = -1; ky <= 1; ky++) {
                        for (int kx = -1; kx <= 1; kx++) {
                            int pixel = gray[y + ky][x + kx];

                            sumX += pixel * gx[ky + 1][kx + 1];
                            sumY += pixel * gy[ky + 1][kx + 1];
                        }
                    }

                    int edge = Math.min(255, Math.abs(sumX) + Math.abs(sumY));
                    int newRgb = (edge << 16) | (edge << 8) | edge;

                    result.setRGB(x, y, newRgb);
                }
            }

            currentImage = result;
            operationDone = true;
            refreshEditedImage();
            showMessage("Konturowanie zostało przeprowadzone pomyślnie!");

        } catch (Exception e) {
            showMessage("Nie udało się wykonać konturowania.", "error");
        }
    }

    private void showScaleDialog() {
        if (currentImage == null) {
            showMessage("Najpierw wczytaj obraz", "error");
            return;
        }

        Dialog<int[]> dialog = new Dialog<>();
        dialog.setTitle("Skalowanie obrazu");

        ButtonType scaleButtonType = new ButtonType("Zmień rozmiar", ButtonBar.ButtonData.OK_DONE);
        ButtonType restoreButtonType = new ButtonType("Przywróć oryginalne", ButtonBar.ButtonData.OTHER);
        dialog.getDialogPane().getButtonTypes().addAll(scaleButtonType, restoreButtonType, ButtonType.CANCEL);

        TextField widthField = new TextField();
        TextField heightField = new TextField();

        widthField.setPromptText("Szerokość");
        heightField.setPromptText("Wysokość");

        VBox box = new VBox(10,
                new Label("Podaj nowe wymiary obrazu:"),
                widthField,
                heightField
        );
        box.setPadding(new Insets(10));

        dialog.getDialogPane().setContent(box);

        dialog.setResultConverter(button -> {
            if (button == restoreButtonType) {
                return new int[]{originalImage.getWidth(), originalImage.getHeight()};
            }

            if (button == scaleButtonType) {
                if (widthField.getText().isBlank() || heightField.getText().isBlank()) {
                    showMessage("Pole jest wymagane", "error");
                    return null;
                }

                try {
                    int width = Integer.parseInt(widthField.getText());
                    int height = Integer.parseInt(heightField.getText());

                    if (width <= 0 || width > 3000 || height <= 0 || height > 3000) {
                        showMessage("Wymiary muszą być z zakresu 1-3000", "error");
                        return null;
                    }

                    return new int[]{width, height};

                } catch (NumberFormatException e) {
                    showMessage("Wpisz poprawne liczby", "error");
                    return null;
                }
            }

            return null;
        });

        dialog.showAndWait().ifPresent(size -> resizeImage(size[0], size[1]));
    }

    private void resizeImage(int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        Graphics2D g2d = result.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(currentImage, 0, 0, width, height, null);
        g2d.dispose();

        currentImage = result;
        operationDone = true;
        refreshEditedImage();
        showMessage("Zmieniono rozmiar obrazu", "success");
    }

    private void rotateLeft() {
        rotateImage(false);
    }

    private void rotateRight() {
        rotateImage(true);
    }

    private void rotateImage(boolean right) {
        if (currentImage == null) {
            showMessage("Najpierw wczytaj obraz", "error");
            return;
        }

        int width = currentImage.getWidth();
        int height = currentImage.getHeight();

        BufferedImage result = new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (right) {
                    result.setRGB(height - 1 - y, x, currentImage.getRGB(x, y));
                } else {
                    result.setRGB(y, width - 1 - x, currentImage.getRGB(x, y));
                }
            }
        }

        currentImage = result;
        operationDone = true;
        refreshEditedImage();

        if (right) {
            showMessage("Obrócono obraz w prawo", "success");
        } else {
            showMessage("Obrócono obraz w lewo", "success");
        }
    }

    private void showSaveDialog() {
        if (currentImage == null) {
            showMessage("Najpierw wczytaj obraz", "error");
            return;
        }

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Zapis obrazu");

        ButtonType saveButtonType = new ButtonType("Zapisz", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        TextField fileNameField = new TextField();
        fileNameField.setPromptText("Nazwa pliku");

        Label warningLabel = new Label();

        if (!operationDone) {
            warningLabel.setText("Na pliku nie zostały wykonane żadne operacje!");
            warningLabel.setStyle("-fx-text-fill: orange;");
        }

        VBox box = new VBox(10,
                warningLabel,
                new Label("Podaj nazwę pliku:"),
                fileNameField
        );
        box.setPadding(new Insets(10));

        dialog.getDialogPane().setContent(box);

        dialog.setResultConverter(button -> {
            if (button == saveButtonType) {
                String name = fileNameField.getText();

                if (name.length() < 3) {
                    showMessage("Wpisz co najmniej 3 znaki", "error");
                    return null;
                }

                if (name.length() > 100) {
                    showMessage("Nazwa może mieć maksymalnie 100 znaków", "error");
                    return null;
                }

                return name;
            }

            return null;
        });

        dialog.showAndWait().ifPresent(this::saveImage);
    }

    private void saveImage(String name) {
        String cleanName = name;

        if (!cleanName.toLowerCase().endsWith(".jpg")) {
            cleanName += ".jpg";
        }

        String picturesPath = System.getProperty("user.home") + File.separator + "Pictures";
        File outputFile = new File(picturesPath, cleanName);

        if (outputFile.exists()) {
            showMessage("Plik " + cleanName + " już istnieje w systemie. Podaj inną nazwę pliku!", "error");
            return;
        }

        try {
            ImageIO.write(currentImage, "jpg", outputFile);
            showMessage("Zapisano obraz w pliku " + cleanName, "success");

        } catch (IOException e) {
            showMessage("Nie udało się zapisać pliku " + cleanName, "error");
        }
    }

    private void refreshEditedImage() {
        editedImageView.setImage(SwingFXUtils.toFXImage(currentImage, null));
    }

    private BufferedImage copyImage(BufferedImage source) {
        BufferedImage copy = new BufferedImage(
                source.getWidth(),
                source.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g2d = copy.createGraphics();
        g2d.drawImage(source, 0, 0, null);
        g2d.dispose();

        return copy;
    }

    private void showMessage(String text, String type) {
        messageLabel.setText(text);

        switch (type) {
            case "success" -> messageLabel.setStyle("-fx-text-fill: green; -fx-font-size: 14px;");
            case "error" -> messageLabel.setStyle("-fx-text-fill: red; -fx-font-size: 14px;");
            case "warning" -> messageLabel.setStyle("-fx-text-fill: orange; -fx-font-size: 14px;");
            default -> messageLabel.setStyle("-fx-text-fill: black; -fx-font-size: 14px;");
        }
    }

    private void showMessage(String text) {
        showMessage(text, "success");
    }

    public static void main(String[] args) {
        launch();
    }
}