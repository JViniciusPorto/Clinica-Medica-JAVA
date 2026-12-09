package clinica_medica.ui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Screen;
import javafx.stage.Stage;

import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.InicializadorSistema;
import clinica_medica.ui.core.Navegador;

/** Aplicação JavaFX: inicializa o sistema (repositórios e services) e abre a tela de login. */
public class MainApp extends Application {

    @Override
    public void start(Stage palco) {
        // textos de calendário, meses e dias em português
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("pt-BR"));
        ContextoSistema contexto;
        try {
            contexto = InicializadorSistema.criar();
        } catch (RuntimeException erro) {
            Alert alerta = new Alert(Alert.AlertType.ERROR,
                    "Não foi possível carregar os dados do sistema.\n\n" + erro.getMessage(), ButtonType.OK);
            alerta.setHeaderText("Falha ao iniciar");
            alerta.showAndWait();
            Platform.exit();
            return;
        }

        // resolução de referência 1440 x 900 (reduzida se a tela for menor)
        Rectangle2D tela = Screen.getPrimary().getVisualBounds();
        palco.setWidth(Math.min(1440, tela.getWidth()));
        palco.setHeight(Math.min(900, tela.getHeight()));
        palco.setMinWidth(Math.min(1180, tela.getWidth()));
        palco.setMinHeight(Math.min(720, tela.getHeight()));
        palco.setTitle("VidaPlena — Clínica Médica");

        new Navegador(palco, contexto).iniciar();
    }
}
