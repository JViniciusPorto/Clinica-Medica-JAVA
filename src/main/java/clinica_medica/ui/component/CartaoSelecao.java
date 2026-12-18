package clinica_medica.ui.component;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import clinica_medica.ui.util.Cores;

/**
 * Card de seleção única (gênero, tipo de usuário, plano, especialidade):
 * um ToggleButton estilizado, com indicador de rádio, que fica azul-claro quando selecionado.
 */
public class CartaoSelecao<T> extends ToggleButton {
    private final T valor;

    public CartaoSelecao(T valor, String titulo, String subtitulo, Icone icone, ToggleGroup grupo) {
        this.valor = valor;
        getStyleClass().add("cartao-selecao");
        setToggleGroup(grupo);
        setMaxWidth(Double.MAX_VALUE);
        setMnemonicParsing(false);
        setMaxHeight(Region.USE_PREF_SIZE);
        setWrapText(false);

        Region miolo = new Region();
        miolo.getStyleClass().add("radio-miolo");
        StackPane indicador = new StackPane(miolo);
        indicador.getStyleClass().add("radio-indicador");
        indicador.setMinSize(18, 18);
        indicador.setMaxSize(18, 18);

        VBox textos = new VBox(2);
        textos.setAlignment(Pos.CENTER_LEFT);
        Label rotuloTitulo = new Label(titulo);
        rotuloTitulo.getStyleClass().add("cartao-titulo");
        textos.getChildren().add(rotuloTitulo);
        if (subtitulo != null) {
            Label rotuloSub = new Label(subtitulo);
            rotuloSub.getStyleClass().add("legenda");
            rotuloSub.setWrapText(false);
            textos.getChildren().add(rotuloSub);
        }

        HBox conteudo = new HBox(12);
        conteudo.setAlignment(Pos.CENTER_LEFT);
        conteudo.getChildren().add(indicador);
        if (icone != null) {
            Node icon = Icones.criar(icone, 20, Cores.PRIMARIA);
            conteudo.getChildren().add(icon);
        }
        HBox.setHgrow(textos, Priority.ALWAYS);
        conteudo.getChildren().add(textos);
        setGraphic(conteudo);

        // não permite "desmarcar" clicando de novo: a seleção é sempre única
        setOnAction(e -> setSelected(true));
    }

    public T getValor() {
        return valor;
    }
}
