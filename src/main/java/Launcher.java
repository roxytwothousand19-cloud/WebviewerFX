/**
 * Startpunt dat NIET van {@link javafx.application.Application} erft.
 *
 * Hierdoor kan de applicatie vanaf het class-path draaien zonder dat elke
 * JavaFX-module (inclusief de sinds JDK 26 losgekoppelde module
 * {@code jdk.jsobject}) expliciet op het module-path gezet moet worden.
 */
public class Launcher {
    public static void main(String[] args) {
        WebEditorApp.main(args);
    }
}
