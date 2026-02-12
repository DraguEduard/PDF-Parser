package ro.prospectparser.gui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import ro.prospectparser.license.LicenseManager;
import ro.prospectparser.output.PdfGenerator;
import ro.prospectparser.output.TxtGenerator;
import ro.prospectparser.parser.PdfExtractor;
import ro.prospectparser.parser.ProspectData;
import ro.prospectparser.parser.SectionParser;

import java.io.File;

/**
 * Fereastra principala a aplicatiei ProspectParser Pro.
 * Developed by Dragu Eduard
 */
public class MainWindow extends Application {

    private final LicenseManager licenseManager = new LicenseManager();
    private ProspectData currentData = null;
    private File currentPdfFile = null;

    private TextArea previewArea;
    private Label statusLabel;
    private Label fileLabel;
    private Label licStatusLabel;
    private Button btnSelectPdf;
    private Button btnExport;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("ProspectParser Pro v1.0 — Developed by Dragu Eduard");
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(600);

        // Verifica licenta
        boolean licenseOk = licenseManager.checkSavedLicense();

        if (!licenseOk) {
            // Trial expirat - cere serial key
            showLicenseDialog(primaryStage, true);
            if (!licenseManager.isValid()) {
                Platform.exit();
                return;
            }
        }

        // Creeaza interfata principala
        Scene scene = new Scene(createMainLayout(primaryStage), 900, 700);
        primaryStage.setScene(scene);
        primaryStage.show();

        // Daca e trial, arata mesaj de informare
        if (licenseManager.isTrial()) {
            int days = licenseManager.getTrialDaysRemaining();
            Alert trialAlert = new Alert(Alert.AlertType.INFORMATION);
            trialAlert.setTitle("Versiune Trial");
            trialAlert.setHeaderText("ProspectParser Pro — Trial Activ");
            trialAlert.setContentText(
                    "Aveți " + days + " zile rămase din perioada de trial.\n\n" +
                    "Pentru a continua după expirare, contactați-ne pentru o cheie de licență.\n\n" +
                    "Developed by Dragu Eduard");
            trialAlert.showAndWait();
        }
    }

    /**
     * Dialogul de activare a licentei.
     */
    private void showLicenseDialog(Stage owner, boolean trialExpired) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Activare ProspectParser Pro");

        if (trialExpired) {
            dialog.setHeaderText("Perioada de trial a expirat!\nIntroduceți cheia de licență pentru a continua.");
        } else {
            dialog.setHeaderText("Introduceți cheia de licență");
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        Label infoLabel = new Label("Format: PPRO-XXXX-XXXX-XXXX");
        infoLabel.setStyle("-fx-text-fill: #666666; -fx-font-size: 11px;");

        TextField keyField = new TextField();
        keyField.setPromptText("PPRO-XXXX-XXXX-XXXX");
        keyField.setPrefWidth(300);
        keyField.setStyle("-fx-font-size: 14px; -fx-font-family: 'Monospaced';");

        Label errorLabel = new Label("");
        errorLabel.setStyle("-fx-text-fill: #cc0000; -fx-font-size: 11px;");

        Label creditLabel = new Label("Developed by Dragu Eduard");
        creditLabel.setStyle("-fx-text-fill: #999999; -fx-font-size: 10px;");

        grid.add(new Label("Cheie de licență:"), 0, 0);
        grid.add(keyField, 1, 0);
        grid.add(infoLabel, 1, 1);
        grid.add(errorLabel, 1, 2);
        grid.add(creditLabel, 1, 3);

        dialog.getDialogPane().setContent(grid);

        ButtonType activateButton = new ButtonType("Activează", ButtonBar.ButtonData.OK_DONE);
        ButtonType exitButton = new ButtonType("Ieșire", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(activateButton, exitButton);

        final Button btnActivate = (Button) dialog.getDialogPane().lookupButton(activateButton);
        btnActivate.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            String key = keyField.getText().trim().toUpperCase();
            if (key.isEmpty()) {
                errorLabel.setText("Introduceți o cheie de licență.");
                event.consume();
                return;
            }
            if (!licenseManager.activate(key)) {
                errorLabel.setText("Cheie de licență invalidă! Verificați și încercați din nou.");
                event.consume();
            }
        });

        dialog.setResultConverter(buttonType -> {
            if (buttonType == activateButton) {
                return keyField.getText();
            }
            return null;
        });

        Platform.runLater(keyField::requestFocus);
        dialog.showAndWait();
    }

    /**
     * Creeaza layout-ul principal al aplicatiei.
     */
    private VBox createMainLayout(Stage stage) {
        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: #f5f5f5;");

        // === Header ===
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(15, 20, 15, 20));
        header.setStyle("-fx-background-color: #1a1a2e;");

        Label titleLabel = new Label("ProspectParser Pro");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 18));
        titleLabel.setStyle("-fx-text-fill: white;");

        Label versionLabel = new Label("  v1.0 — Developed by Dragu Eduard");
        versionLabel.setStyle("-fx-text-fill: #aaaaaa; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Status licenta
        licStatusLabel = new Label();
        if (licenseManager.isTrial()) {
            int days = licenseManager.getTrialDaysRemaining();
            licStatusLabel.setText("⏳ Trial: " + days + " zile rămase");
            licStatusLabel.setStyle("-fx-text-fill: #FF9800; -fx-font-size: 11px;");
        } else {
            licStatusLabel.setText("✓ Licență activă");
            licStatusLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 11px;");
        }

        // Buton activare (pentru trial)
        if (licenseManager.isTrial()) {
            Button btnActivate = new Button("Activează");
            btnActivate.setStyle(
                    "-fx-background-color: #FF9800; -fx-text-fill: white; " +
                    "-fx-font-size: 10px; -fx-padding: 4 12; -fx-cursor: hand;");
            btnActivate.setOnAction(e -> {
                showLicenseDialog(stage, false);
                if (!licenseManager.isTrial() && licenseManager.isValid()) {
                    licStatusLabel.setText("✓ Licență activă");
                    licStatusLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 11px;");
                    // Elimina butonul de activare
                    ((HBox) btnActivate.getParent()).getChildren().remove(btnActivate);
                }
            });
            header.getChildren().addAll(titleLabel, versionLabel, spacer, licStatusLabel,
                    new Label("  "), btnActivate);
        } else {
            header.getChildren().addAll(titleLabel, versionLabel, spacer, licStatusLabel);
        }

        // === Toolbar ===
        HBox toolbar = new HBox(15);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(12, 20, 12, 20));
        toolbar.setStyle("-fx-background-color: #ffffff; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");

        btnSelectPdf = new Button("📂 Selectează PDF");
        btnSelectPdf.setStyle(
                "-fx-background-color: #2196F3; -fx-text-fill: white; " +
                "-fx-font-size: 13px; -fx-padding: 8 20; -fx-cursor: hand;");
        btnSelectPdf.setOnAction(e -> selectPdf(stage));

        fileLabel = new Label("Niciun fișier selectat");
        fileLabel.setStyle("-fx-text-fill: #888888; -fx-font-size: 12px;");

        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, Priority.ALWAYS);

        btnExport = new Button("💾 Exportă PDF + TXT");
        btnExport.setStyle(
                "-fx-background-color: #4CAF50; -fx-text-fill: white; " +
                "-fx-font-size: 13px; -fx-padding: 8 20; -fx-cursor: hand;");
        btnExport.setDisable(true);
        btnExport.setOnAction(e -> exportFiles(stage));

        toolbar.getChildren().addAll(btnSelectPdf, fileLabel, spacer2, btnExport);

        // === Preview Area ===
        previewArea = new TextArea();
        previewArea.setEditable(false);
        previewArea.setWrapText(true);
        previewArea.setStyle(
                "-fx-font-family: 'Monospaced'; -fx-font-size: 12px; " +
                "-fx-control-inner-background: #fafafa;");
        previewArea.setPromptText("Selectați un PDF pentru a vedea datele extrase...");
        VBox.setVgrow(previewArea, Priority.ALWAYS);

        VBox previewContainer = new VBox(previewArea);
        previewContainer.setPadding(new Insets(10, 20, 10, 20));
        VBox.setVgrow(previewContainer, Priority.ALWAYS);

        // === Status Bar ===
        HBox statusBar = new HBox();
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.setPadding(new Insets(8, 20, 8, 20));
        statusBar.setStyle("-fx-background-color: #ffffff; -fx-border-color: #e0e0e0; -fx-border-width: 1 0 0 0;");

        statusLabel = new Label("Gata. — Developed by Dragu Eduard");
        statusLabel.setStyle("-fx-text-fill: #666666; -fx-font-size: 11px;");

        statusBar.getChildren().add(statusLabel);

        root.getChildren().addAll(header, toolbar, previewContainer, statusBar);
        return root;
    }

    private void selectPdf(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Selectează prospectul PDF");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Fișiere PDF", "*.pdf"));

        String lastDir = System.getProperty("user.home");
        fileChooser.setInitialDirectory(new File(lastDir));

        File selectedFile = fileChooser.showOpenDialog(stage);
        if (selectedFile == null) return;

        currentPdfFile = selectedFile;
        fileLabel.setText(selectedFile.getName());
        fileLabel.setStyle("-fx-text-fill: #333333; -fx-font-size: 12px; -fx-font-weight: bold;");
        statusLabel.setText("Se procesează: " + selectedFile.getName() + "...");

        new Thread(() -> {
            try {
                PdfExtractor extractor = new PdfExtractor();
                String text = extractor.extractText(selectedFile);

                // DEBUG: salveaza textul extras pentru diagnoza
                try {
                    File debugFile = new File(selectedFile.getParent(), selectedFile.getName() + "_DEBUG.txt");
                    java.io.FileWriter fw = new java.io.FileWriter(debugFile, java.nio.charset.StandardCharsets.UTF_8);
                    fw.write("=== FIRST 500 CHARS ===\n");
                    fw.write(text.substring(0, Math.min(500, text.length())));
                    fw.write("\n\n=== CHAR CODES (first 200) ===\n");
                    for (int i = 0; i < Math.min(200, text.length()); i++) {
                        char c = text.charAt(i);
                        if (c > 127 || c == '\n') {
                            fw.write(String.format("[%d] U+%04X '%c'\n", i, (int)c, c));
                        }
                    }
                    fw.write("\n=== FULL TEXT ===\n");
                    fw.write(text);
                    fw.close();
                } catch (Exception ignored) {}

                SectionParser parser = new SectionParser();
                ProspectData data = parser.parse(text);

                Platform.runLater(() -> {
                    currentData = data;
                    btnExport.setDisable(false);
                    displayPreview(data);

                    if (!parser.getWarnings().isEmpty()) {
                        statusLabel.setText("⚠ Procesare cu avertismente: " +
                                String.join("; ", parser.getWarnings()));
                        statusLabel.setStyle("-fx-text-fill: #FF9800; -fx-font-size: 11px;");
                    } else {
                        statusLabel.setText("✓ Procesat cu succes: " + data.getNumeProdus());
                        statusLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 11px;");
                    }
                });

            } catch (Exception ex) {
                Platform.runLater(() -> {
                    statusLabel.setText("✗ Eroare: " + ex.getMessage());
                    statusLabel.setStyle("-fx-text-fill: #F44336; -fx-font-size: 11px;");
                    previewArea.setText("Eroare la procesarea fișierului:\n" + ex.getMessage());
                });
            }
        }).start();
    }

    private void displayPreview(ProspectData data) {
        StringBuilder sb = new StringBuilder();
        String sep = "═".repeat(60);

        sb.append(sep).append("\n");
        sb.append("  ").append(data.getNumeProdus()).append("\n");
        if (data.getSubstanteActiveDCI() != null && !data.getSubstanteActiveDCI().isEmpty()) {
            sb.append("  ").append(data.getSubstanteActiveDCI()).append("\n");
        }
        sb.append("  Fabricant: ").append(data.getFabricant()).append("\n");
        sb.append("  Nr. autorizație: ").append(data.getNrAutorizatie()).append("\n");
        sb.append("  Data revizuire: ").append(data.getDataRevizuire()).append("\n");
        sb.append(sep).append("\n\n");

        sb.append("INDICAȚII:\n").append(data.getIndicatii()).append("\n\n");
        sb.append("CONTRAINDICAȚII:\n").append(data.getContraindicatii()).append("\n\n");
        sb.append("PRECAUȚII:\n").append(data.getPrecautii()).append("\n\n");
        sb.append("SARCINA, ALĂPTAREA ȘI FERTILITATEA:\n").append(data.getSarcinaAlaptare()).append("\n\n");
        sb.append("CONDUCEREA VEHICULELOR:\n").append(data.getConducereVehicule()).append("\n\n");
        sb.append("MOD DE ADMINISTRARE:\n").append(data.getModAdministrare()).append("\n\n");
        sb.append("COMPOZIȚIE:\n").append(data.getCompozitie()).append("\n\n");
        sb.append("PREZENTARE:\n").append(data.getPrezentare()).append("\n\n");

        sb.append(sep).append("\n");
        sb.append("Developed by Dragu Eduard\n");

        previewArea.setText(sb.toString());
        previewArea.positionCaret(0);
    }

    private void exportFiles(Stage stage) {
        if (currentData == null || currentPdfFile == null) return;

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Salvează fișierele exportate");
        fileChooser.setInitialFileName(currentData.toFileName() + ".pdf");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PDF", "*.pdf"));

        if (currentPdfFile.getParentFile() != null) {
            fileChooser.setInitialDirectory(currentPdfFile.getParentFile());
        }

        File saveFile = fileChooser.showSaveDialog(stage);
        if (saveFile == null) return;

        String basePath = saveFile.getAbsolutePath();
        if (basePath.toLowerCase().endsWith(".pdf")) {
            basePath = basePath.substring(0, basePath.length() - 4);
        }

        File pdfFile = new File(basePath + ".pdf");
        File txtFile = new File(basePath + ".txt");

        statusLabel.setText("Se exportă...");
        btnExport.setDisable(true);

        final String finalBasePath = basePath;
        new Thread(() -> {
            try {
                PdfGenerator pdfGen = new PdfGenerator();
                pdfGen.generate(currentData, pdfFile);

                TxtGenerator txtGen = new TxtGenerator();
                txtGen.generate(currentData, txtFile);

                Platform.runLater(() -> {
                    statusLabel.setText("✓ Exportat cu succes: " + pdfFile.getName() + " + " + txtFile.getName());
                    statusLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 11px;");
                    btnExport.setDisable(false);

                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Export reușit");
                    alert.setHeaderText("Fișierele au fost salvate:");
                    alert.setContentText(
                            "📄 " + pdfFile.getName() + "\n" +
                            "📝 " + txtFile.getName() + "\n\n" +
                            "Locație: " + pdfFile.getParentFile().getAbsolutePath() + "\n\n" +
                            "Developed by Dragu Eduard");
                    alert.showAndWait();
                });

            } catch (Exception ex) {
                Platform.runLater(() -> {
                    statusLabel.setText("✗ Eroare la export: " + ex.getMessage());
                    statusLabel.setStyle("-fx-text-fill: #F44336; -fx-font-size: 11px;");
                    btnExport.setDisable(false);

                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Eroare");
                    alert.setHeaderText("Eroare la exportarea fișierelor");
                    alert.setContentText(ex.getMessage());
                    alert.showAndWait();
                });
            }
        }).start();
    }
}
