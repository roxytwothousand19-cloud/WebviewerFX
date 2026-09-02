# XML / SVG Editor & Viewer - JavaFX Application

Een JavaFX-toepassing met een XML/SVG-editor en een WebView, om te testen of
bepaalde SVG-elementen in de browser (WebKit) werken.

## Functies

✨ **Twee tabbladen:**
1. **📝 XML / SVG** - Editor met XML-syntax-highlighting
2. **🌐 Web Viewer** - Bekijkt de gerenderde SVG/XML

🛠️ **Toolbar-knoppen:**
- 🔄 **Renderen** - Rendert de editor-inhoud in de WebView en springt naar dat tabblad.
  SVG (`<svg …>` of een XML-prolog gevolgd door `<svg>`) wordt als `image/svg+xml`
  geladen, de rest als `text/html`.
- 💾 **Opslaan** - Slaat de editor-inhoud op als bestand in de map `scriptjes/`
  (in de projectroot). Standaard-bestandsnaam `script-<datum>-<tijd>.svg`/`.xml`;
  de map wordt automatisch aangemaakt.
- 🗑️ **Wissen** - Leegt de editor
- 📐 **Voorbeeld-SVG** - Laadt een voorbeeld-SVG in de editor

## Vereisten

- Java Development Kit (JDK) 25 of 26
- Maven 3.9 of hoger

JavaFX, RichTextFX en de sinds JDK 26 losgekoppelde module `jdk.jsobject`
worden allemaal door Maven opgehaald; een losse JavaFX SDK is niet nodig.

## Compileren en uitvoeren

```bash
mvn clean compile   # compileren
mvn exec:java       # starten
```

Of gebruik het meegeleverde script:

```bash
./build.sh
```

De applicatie start via de klasse `Launcher` (die niet van
`javafx.application.Application` erft). Daardoor draait alles vanaf het
class-path en is er geen module-path-configuratie voor `jdk.jsobject` nodig.

## Gebruik

1. Start de applicatie
2. Type of plak XML / SVG in het **📝 XML / SVG**-tabblad
3. Klik op "🔄 Renderen" - de WebView toont het resultaat
4. "📐 Voorbeeld-SVG" zet een startvoorbeeld klaar

## Voorbeeld

```svg
<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200">
    <circle cx="100" cy="100" r="50" fill="blue" />
</svg>
```

## Troubleshooting

**`java.lang.module.FindException: Module jdk.jsobject not found`:**
- Ontstaat als `javafx.web` op het module-path staat op JDK 26 (die de module
  `jdk.jsobject` niet meer bevat). Draai in plaats daarvan via `mvn exec:java`
  of de `Launcher`-klasse, zodat alles vanaf het class-path laadt.

**`IncompatibleClassChangeError` op `TextFlow.getUnderlineShape`:**
- RichTextFX ouder dan 0.11.7 is niet compatibel met JavaFX 25/26. Gebruik
  `richtextfx` 0.11.7 of hoger (staat in `pom.xml`).

**WebView blijft leeg na renderen:**
- Bij `image/svg+xml` moet de SVG welgevormde XML zijn (elke tag gesloten, één root-element).
- Een `<svg>` zonder `xmlns="http://www.w3.org/2000/svg"` rendert niet als los SVG-document.

**`-fx-font-weight: bold` in `xml-highlighting.css` doet niets:**
- Het lettertype heeft geen bold-variant. `Monaco` bestaat alleen als Regular;
  gebruik `Menlo` of `Courier New`. Zet font-family/-size in de stylesheet, niet
  inline in Java, zodat ze samen met `-fx-font-weight` gecombineerd worden.

## Structuur

```
WebviewerFX/
├── src/main/java/
│   ├── WebEditorApp.java   # JavaFX-applicatie (editor + web viewer)
│   └── Launcher.java       # Startklasse (class-path launcher)
├── src/main/resources/
│   └── xml-highlighting.css # Kleuren voor de syntax-highlighting
├── scriptjes/              # Hier komen opgeslagen scripts terecht
├── pom.xml                 # Maven-build en dependencies
├── build.sh                # mvn clean compile + exec:java
└── README.md               # Dit bestand
```

## Licentie

Dit project is vrij te gebruiken voor educatieve doeleinden.
