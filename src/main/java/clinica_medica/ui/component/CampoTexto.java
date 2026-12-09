package clinica_medica.ui.component;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;

import clinica_medica.ui.util.Cores;

/**
 * Campo de entrada com ícone à esquerda. Na versão de senha, um ícone de olho
 * alterna entre mostrar e ocultar o texto (PasswordField + TextField alternados).
 */
public class CampoTexto extends HBox {
    private final TextField campoVisivel = new TextField();
    private final PasswordField campoSenha;
    private final TextInputControl ativo;

    public CampoTexto(Icone icone, String dica) {
        this(icone, dica, false);
    }

    public CampoTexto(Icone icone, String dica, boolean senha) {
        getStyleClass().add("campo-entrada");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(10);
        if (icone != null) getChildren().add(Icones.criar(icone, 18, Cores.TEXTO_2));

        campoVisivel.setPromptText(dica);
        campoVisivel.getStyleClass().add("campo-interno");

        if (senha) {
            campoSenha = new PasswordField();
            campoSenha.setPromptText(dica);
            campoSenha.getStyleClass().add("campo-interno");
            campoVisivel.textProperty().bindBidirectional(campoSenha.textProperty());
            campoVisivel.setVisible(false);
            campoVisivel.setManaged(false);

            Node olho = Icones.criar(Icone.OLHO, 18, Cores.TEXTO_2);
            StackPane botaoOlho = new StackPane(olho);
            botaoOlho.setCursor(Cursor.HAND);
            botaoOlho.setOnMouseClicked(e -> alternar());

            HBox.setHgrow(campoSenha, Priority.ALWAYS);
            HBox.setHgrow(campoVisivel, Priority.ALWAYS);
            getChildren().addAll(campoSenha, campoVisivel, botaoOlho);
            ativo = campoSenha;
        } else {
            campoSenha = null;
            HBox.setHgrow(campoVisivel, Priority.ALWAYS);
            getChildren().add(campoVisivel);
            ativo = campoVisivel;
        }

        campoVisivel.focusedProperty().addListener((o, a, foco) -> marcarFoco(foco));
        if (campoSenha != null) campoSenha.focusedProperty().addListener((o, a, foco) -> marcarFoco(foco));
    }

    private void alternar() {
        boolean mostrar = !campoVisivel.isVisible();
        campoVisivel.setVisible(mostrar);
        campoVisivel.setManaged(mostrar);
        campoSenha.setVisible(!mostrar);
        campoSenha.setManaged(!mostrar);
        (mostrar ? campoVisivel : campoSenha).requestFocus();
    }

    private void marcarFoco(boolean foco) {
        if (foco) {
            if (!getStyleClass().contains("campo-foco")) getStyleClass().add("campo-foco");
        } else {
            getStyleClass().remove("campo-foco");
        }
    }

    public String getTexto() {
        return ativo.getText() == null ? "" : ativo.getText();
    }

    public void setTexto(String texto) {
        ativo.setText(texto);
    }

    public TextField campo() {
        return campoVisivel;
    }

    /** Executa a ação ao pressionar Enter no campo. */
    public void aoPressionarEnter(Runnable acao) {
        campoVisivel.setOnAction(e -> acao.run());
        if (campoSenha != null) campoSenha.setOnAction(e -> acao.run());
    }

    public TextInputControl entrada() {
        return ativo;
    }

    public void setDesabilitado(boolean desabilitado) {
        setDisable(desabilitado);
    }
}
