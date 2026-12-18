package clinica_medica.ui.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Icones;

/** Moldura comum das telas de cadastro: título, indicador de etapas e cartão central. */
final class CadastroLayout {
    private CadastroLayout() {}

    static Node montar(int etapaAtual, Node conteudoDoCartao) {
        Label titulo = Componentes.rotulo("Criar conta", "titulo-tela", "titulo-centralizado");

        HBox etapas = new HBox(14,
                etapa(1, "Dados pessoais", etapaAtual),
                linhaEntreEtapas(etapaAtual > 1),
                etapa(2, "Dados específicos", etapaAtual));
        etapas.setAlignment(Pos.CENTER);

        VBox cartao = new VBox(conteudoDoCartao);
        cartao.getStyleClass().addAll("card", "card-cadastro");
        cartao.setPadding(new Insets(28, 32, 28, 32));
        cartao.setMaxWidth(760);

        VBox coluna = new VBox(18, titulo, etapas, cartao);
        coluna.setAlignment(Pos.TOP_CENTER);
        coluna.setPadding(new Insets(40, 24, 40, 24));

        ScrollPane rolagem = new ScrollPane(new StackPane(coluna));
        rolagem.setFitToWidth(true);
        rolagem.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rolagem.getStyleClass().addAll("conteudo-scroll", "tela-fundo");
        return rolagem;
    }

    private static Node etapa(int numero, String texto, int etapaAtual) {
        StackPane bola = new StackPane();
        bola.setMinSize(26, 26);
        bola.setMaxSize(26, 26);
        bola.getStyleClass().add("etapa-bola");
        if (numero < etapaAtual) {
            bola.getStyleClass().add("etapa-concluida");
            bola.getChildren().add(Icones.criar(Icone.CHECK, 14, "#FFFFFF"));
        } else {
            bola.getStyleClass().add(numero == etapaAtual ? "etapa-atual" : "etapa-futura");
            bola.getChildren().add(Componentes.rotulo(String.valueOf(numero), "etapa-numero"));
        }
        Label rotulo = Componentes.rotulo(texto, numero <= etapaAtual ? "etapa-texto-ativa" : "etapa-texto");
        HBox caixa = new HBox(8, bola, rotulo);
        caixa.setAlignment(Pos.CENTER_LEFT);
        return caixa;
    }

    private static Node linhaEntreEtapas(boolean ativa) {
        Region linha = new Region();
        linha.setPrefSize(110, 2);
        linha.setMaxHeight(2);
        linha.getStyleClass().add(ativa ? "etapa-linha-ativa" : "etapa-linha");
        HBox.setHgrow(linha, Priority.NEVER);
        return linha;
    }
}
