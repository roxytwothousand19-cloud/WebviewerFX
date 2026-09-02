# XML / SVG Editor & Viewer - JavaFX Application

Een JavaFX-toepassing met een XML/SVG-editor en een WebView, om te testen of
bepaalde SVG-elementen in de browser (WebKit) werken.


## Vereisten

- Java Development Kit (JDK) 25 of 26
- Maven 3.9 of hoger

JavaFX, RichTextFX en de sinds JDK 26 losgekoppelde module `jdk.jsobject`
worden allemaal door Maven opgehaald; een losse JavaFX SDK is niet nodig.


## Voorbeeld

```svg
<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200">
    <circle cx="100" cy="100" r="50" fill="blue" />
</svg>
``` 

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

