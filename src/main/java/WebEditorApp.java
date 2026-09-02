import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.LineNumberFactory;
import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kleine editor voor XML / SVG met een WebView ernaast, om te testen of
 * bepaalde SVG-elementen in de browser (WebKit) werken.
 */
public class WebEditorApp extends Application {

    // --- XML/SVG syntax highlighting -------------------------------------
    // Gebaseerd op de XML-editor demo van RichTextFX.
    private static final Pattern XML_TAG = Pattern.compile(
            "(?<ELEMENT>(</?\\h*)(\\w[\\w:.-]*)([^<>]*)(\\h*/?>))"
            + "|(?<COMMENT><!--(?:.|\\R)*?-->)"
            + "|(?<CDATA><!\\[CDATA\\[(?:.|\\R)*?]]>)"
            + "|(?<PROLOG><\\?(?:.|\\R)*?\\?>)");

    private static final Pattern ATTRIBUTES =
            Pattern.compile("([\\w:.-]+\\h*)(=)(\\h*\"[^\"]*\")");

    private static final int GROUP_OPEN_BRACKET = 2;
    private static final int GROUP_ELEMENT_NAME = 3;
    private static final int GROUP_ATTRIBUTES_SECTION = 4;
    private static final int GROUP_CLOSE_BRACKET = 5;
    private static final int GROUP_ATTRIBUTE_NAME = 1;
    private static final int GROUP_EQUAL_SYMBOL = 2;
    private static final int GROUP_ATTRIBUTE_VALUE = 3;

    /** Map waarin ingevoerde scripts worden opgeslagen (root van het project). */
    private static final Path SCRIPTS_DIR = Path.of(System.getProperty("user.dir"), "scriptjes");

    private static final DateTimeFormatter FILE_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final String SAMPLE_SVG = """
            <svg xmlns="http://www.w3.org/2000/svg" width="320" height="200" viewBox="0 0 320 200">
                <rect x="10" y="10" width="130" height="90" rx="10" fill="#7c4dff"/>
                <circle cx="230" cy="60" r="45" fill="#2e7d32"/>
                <text x="16" y="150" font-family="sans-serif" font-size="18">SVG-test</text>
                <line x1="10" y1="175" x2="310" y2="175" stroke="#333" stroke-width="2"/>
            </svg>
            """;

    private CodeArea codeEditor;
    private WebView webViewer;
    private Label statusLabel;
    private TabPane tabPane;
    private Tab viewerTab;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("XML / SVG Editor & Viewer - JavaFX");
        primaryStage.setWidth(1200);
        primaryStage.setHeight(800);

        BorderPane root = new BorderPane();
        root.setTop(createToolbar());
        root.setCenter(createTabPane());

        statusLabel = new Label("Klaar");
        statusLabel.setPadding(new Insets(5));
        statusLabel.setStyle("-fx-font-size: 11;");
        root.setBottom(statusLabel);

        primaryStage.setScene(new Scene(root));
        primaryStage.show();
    }

    private HBox createToolbar() {
        HBox toolbar = new HBox(10);
        toolbar.setPadding(new Insets(10));
        toolbar.setStyle("-fx-background-color: #f0f0f0; -fx-border-color: #ddd; -fx-border-width: 0 0 1 0;");

        Button renderBtn = new Button("🔄 Renderen");
        renderBtn.setStyle("-fx-padding: 8 15 8 15; -fx-font-size: 12;");
        renderBtn.setOnAction(e -> renderContent());

        Button clearBtn = new Button("🗑️  Wissen");
        clearBtn.setStyle("-fx-padding: 8 15 8 15; -fx-font-size: 12;");
        clearBtn.setOnAction(e -> codeEditor.clear());

        Button openBtn = new Button("💾 Open");
        openBtn.setStyle("-fx-padding: 8 15 8 15; -fx-font-size: 12;");
        openBtn.setOnAction(e -> openContent());

        Button saveBtn = new Button("💾 Opslaan");
        saveBtn.setStyle("-fx-padding: 8 15 8 15; -fx-font-size: 12;");
        saveBtn.setOnAction(e -> saveContent());

        Button sampleBtn = new Button("📐 Voorbeeld-SVG");
        sampleBtn.setStyle("-fx-padding: 8 15 8 15; -fx-font-size: 12;");
        sampleBtn.setOnAction(e -> codeEditor.replaceText(SAMPLE_SVG));

        toolbar.getChildren().addAll(renderBtn, openBtn, saveBtn, clearBtn, sampleBtn);
        return toolbar;
    }

    private TabPane createTabPane() {
        tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        viewerTab = createViewerTab();
        tabPane.getTabs().addAll(createEditorTab(), viewerTab);
        return tabPane;
    }

    private Tab createEditorTab() {
        Tab tab = new Tab("📝 XML / SVG");

        VBox container = new VBox(5);
        container.setPadding(new Insets(10));

        Label instructionLabel = new Label("Voer XML of SVG in en klik op \"Renderen\" om het in de browser te bekijken:");
        instructionLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #666;");

        codeEditor = new CodeArea();
        codeEditor.setWrapText(true);
        // Let op: font-family/-size NIET inline zetten. Een inline -fx-font-size
        // of -fx-font-family krijgt voorrang op de stylesheet en blokkeert dan
        // -fx-font-weight/-fx-font-style uit xml-highlighting.css (JavaFX voegt
        // alle -fx-font-* samen tot één property en neemt de hoogste prioriteit).
        codeEditor.setStyle("-fx-padding: 14;");
        codeEditor.setMinHeight(300);
        codeEditor.setParagraphGraphicFactory(LineNumberFactory.get(codeEditor));
        codeEditor.textProperty().addListener((obs, oldText, newText) -> applyXmlSyntaxHighlighting());

        codeEditor.getStylesheets().add(
                WebEditorApp.class.getResource("/xml-highlighting.css").toExternalForm());

        codeEditor.replaceText(SAMPLE_SVG);
        applyXmlSyntaxHighlighting();

        container.getChildren().addAll(instructionLabel, codeEditor);
        VBox.setVgrow(codeEditor, Priority.ALWAYS);

        tab.setContent(container);
        return tab;
    }

    private Tab createViewerTab() {
        Tab tab = new Tab("🌐 Web Viewer");

        VBox container = new VBox();
        container.setPadding(new Insets(5));

        Label viewerLabel = new Label("Gerenderde content:");
        viewerLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #666;");

        webViewer = new WebView();
        webViewer.setStyle("-fx-font-size: 12;");
        // >>> HIER ZET JE DE ALERT AAN <<<
        // Deze handler luistert naar 'alert()' vanuit de webpagina
        webViewer.getEngine().setOnAlert(eventData -> {
            // eventData.getData() bevat de tekst die in de alert() stond
            String bericht = eventData.getData();

            // Maak een echte JavaFX Message Box (Alert) aan
            Alert javaFXAlert = new Alert(AlertType.INFORMATION);
            javaFXAlert.setTitle("Melding uit de WebBrowser");
            javaFXAlert.setHeaderText(null);
            javaFXAlert.setContentText(bericht);
            
            // Toon de popup op het scherm
            javaFXAlert.showAndWait();
        });

        container.getChildren().addAll(viewerLabel, webViewer);
        VBox.setVgrow(webViewer, Priority.ALWAYS);

        tab.setContent(container);
        return tab;
    }

    private void applyXmlSyntaxHighlighting() {
        String text = codeEditor.getText();
        if (text.isEmpty()) {
            return;
        }
        codeEditor.setStyleSpans(0, computeXmlHighlighting(text));
    }

    private static StyleSpans<Collection<String>> computeXmlHighlighting(String text) {
        Matcher matcher = XML_TAG.matcher(text);
        int lastEnd = 0;
        StyleSpansBuilder<Collection<String>> spansBuilder = new StyleSpansBuilder<>();

        while (matcher.find()) {
            spansBuilder.add(Collections.emptyList(), matcher.start() - lastEnd);

            if (matcher.group("COMMENT") != null) {
                spansBuilder.add(Collections.singleton("comment"), matcher.end() - matcher.start());
            } else if (matcher.group("CDATA") != null) {
                spansBuilder.add(Collections.singleton("cdata"), matcher.end() - matcher.start());
            } else if (matcher.group("PROLOG") != null) {
                spansBuilder.add(Collections.singleton("prolog"), matcher.end() - matcher.start());
            } else if (matcher.group("ELEMENT") != null) {
                String attributesText = matcher.group(GROUP_ATTRIBUTES_SECTION);

                spansBuilder.add(Collections.singleton("tagmark"),
                        matcher.end(GROUP_OPEN_BRACKET) - matcher.start(GROUP_OPEN_BRACKET));
                spansBuilder.add(Collections.singleton("anytag"),
                        matcher.end(GROUP_ELEMENT_NAME) - matcher.end(GROUP_OPEN_BRACKET));

                if (!attributesText.isEmpty()) {
                    int lastAttrEnd = 0;
                    Matcher amatcher = ATTRIBUTES.matcher(attributesText);
                    while (amatcher.find()) {
                        spansBuilder.add(Collections.emptyList(), amatcher.start() - lastAttrEnd);
                        spansBuilder.add(Collections.singleton("attribute"),
                                amatcher.end(GROUP_ATTRIBUTE_NAME) - amatcher.start(GROUP_ATTRIBUTE_NAME));
                        spansBuilder.add(Collections.singleton("tagmark"),
                                amatcher.end(GROUP_EQUAL_SYMBOL) - amatcher.end(GROUP_ATTRIBUTE_NAME));
                        spansBuilder.add(Collections.singleton("avalue"),
                                amatcher.end(GROUP_ATTRIBUTE_VALUE) - amatcher.end(GROUP_EQUAL_SYMBOL));
                        lastAttrEnd = amatcher.end();
                    }
                    if (attributesText.length() > lastAttrEnd) {
                        spansBuilder.add(Collections.emptyList(), attributesText.length() - lastAttrEnd);
                    }
                }

                spansBuilder.add(Collections.singleton("tagmark"),
                        matcher.end(GROUP_CLOSE_BRACKET) - matcher.end(GROUP_ATTRIBUTES_SECTION));
            }

            lastEnd = matcher.end();
        }

        spansBuilder.add(Collections.emptyList(), text.length() - lastEnd);
        return spansBuilder.create();
    }

    private void renderContent() {
        try {
            String content = codeEditor.getText();
            if (content.isBlank()) {
                statusLabel.setText("❌ Geen content om te renderen");
                return;
            }

            String mimeType = looksLikeSvg(content) ? "image/svg+xml" : "text/html";

            webViewer.getEngine().loadContent(content, mimeType);
            tabPane.getSelectionModel().select(viewerTab);
            statusLabel.setText("✅ Gerenderd als " + mimeType + " om "
                    + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        } catch (Exception e) {
            statusLabel.setText("❌ Fout: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /** Slaat de editor-inhoud op als bestand in de map {@code scriptjes/}. */
    private void saveContent() {
        String content = codeEditor.getText();
        if (content.isBlank()) {
            statusLabel.setText("❌ Niets om op te slaan");
            return;
        }

        try {
            Files.createDirectories(SCRIPTS_DIR);

            String extension = looksLikeSvg(content) ? ".svg" : ".xml";
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Opslaan in scriptjes");
            chooser.setInitialDirectory(SCRIPTS_DIR.toFile());
            chooser.setInitialFileName("script-" + LocalDateTime.now().format(FILE_TIMESTAMP) + extension);
            chooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("SVG", "*.svg"),
                    new FileChooser.ExtensionFilter("XML", "*.xml"),
                    new FileChooser.ExtensionFilter("Alle bestanden", "*.*"));

            File target = chooser.showSaveDialog(codeEditor.getScene().getWindow());
            if (target == null) {
                statusLabel.setText("Opslaan geannuleerd");
                return;
            }

            Files.writeString(target.toPath(), content);
            statusLabel.setText("💾 Opgeslagen: " + SCRIPTS_DIR.getParent().relativize(target.toPath()));
        } catch (IOException e) {
            statusLabel.setText("❌ Opslaan mislukt: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void openContent() {
        try {
            Files.createDirectories(SCRIPTS_DIR);
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Open script");
            chooser.setInitialDirectory(SCRIPTS_DIR.toFile());
            chooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("SVG", "*.svg"),
                    new FileChooser.ExtensionFilter("XML", "*.xml"),
                    new FileChooser.ExtensionFilter("Alle bestanden", "*.*"));

            File target = chooser.showOpenDialog(codeEditor.getScene().getWindow());
            if (target == null) {
                statusLabel.setText("Openen geannuleerd");
                return;
            }

            String content = Files.readString(target.toPath());
            codeEditor.replaceText(content);
            applyXmlSyntaxHighlighting();
        } catch (IOException e) {
            statusLabel.setText("❌ Openen mislukt: " + e.getMessage());
            e.printStackTrace();
        }
    }
    private static boolean looksLikeSvg(String content) {
        String trimmed = content.stripLeading();
        return trimmed.startsWith("<svg")
                || (trimmed.startsWith("<?xml") && trimmed.contains("<svg"));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
