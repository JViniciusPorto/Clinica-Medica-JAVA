package clinica_medica;

import clinica_medica.ui.MainApp;
import javafx.application.Application;

/**
 * Ponto de entrada da aplicação.
 *
 * Esta classe NÃO estende Application de propósito: iniciar a aplicação JavaFX
 * por uma classe "launcher" evita o erro "JavaFX runtime components are missing"
 * quando o projeto é executado fora do plugin do Maven (por exemplo, pelo VS Code).
 */
public class App {
    public static void main(String[] args) {
        Application.launch(MainApp.class, args);
    }
}
