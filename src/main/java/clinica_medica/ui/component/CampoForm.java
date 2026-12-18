package clinica_medica.ui.component;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import clinica_medica.ui.util.Cores;

/** Rótulo + controle + mensagem de erro junto ao campo (o erro nunca fica só na cor). */
public class CampoForm extends VBox {
    private final Node controle;
    private final HBox linhaErro;
    private final Label textoErro = new Label();

    public CampoForm(String rotulo, Node controle) {
        this.controle = controle;
        setSpacing(6);

        Label titulo = new Label(rotulo);
        titulo.getStyleClass().add("campo-rotulo");

        linhaErro = new HBox(6, Icones.criar(Icone.ALERTA, 13, Cores.ERRO), textoErro);
        linhaErro.setAlignment(Pos.CENTER_LEFT);
        textoErro.getStyleClass().add("campo-erro-texto");
        textoErro.setWrapText(true);
        linhaErro.setVisible(false);
        linhaErro.setManaged(false);

        getChildren().addAll(titulo, controle, linhaErro);
    }

    public void mostrarErro(String mensagem) {
        textoErro.setText(mensagem);
        linhaErro.setVisible(true);
        linhaErro.setManaged(true);
        if (!controle.getStyleClass().contains("campo-invalido")) controle.getStyleClass().add("campo-invalido");
    }

    public void limparErro() {
        linhaErro.setVisible(false);
        linhaErro.setManaged(false);
        controle.getStyleClass().remove("campo-invalido");
    }

    public Node controle() {
        return controle;
    }
}
