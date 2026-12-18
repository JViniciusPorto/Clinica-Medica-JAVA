package clinica_medica.ui.component;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.SituacaoPagamento;
import clinica_medica.ui.util.Cores;

/** Fábrica dos componentes visuais reutilizados em todas as telas. */
public final class Componentes {
    private Componentes() {}

    // ---------- textos ----------

    public static Label rotulo(String texto, String... classes) {
        Label label = new Label(texto);
        label.getStyleClass().addAll(classes);
        return label;
    }

    public static Label titulo(String texto) {
        return rotulo(texto, "titulo-tela");
    }

    public static Label secao(String texto) {
        return rotulo(texto, "titulo-secao");
    }

    public static Label legenda(String texto) {
        return rotulo(texto, "legenda");
    }

    public static Label corpoQuebrado(String texto, String... classes) {
        Label label = rotulo(texto, classes);
        label.setWrapText(true);
        return label;
    }

    public static Region espaco() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        VBox.setVgrow(region, Priority.ALWAYS);
        return region;
    }

    // ---------- contêineres ----------

    public static VBox card(Node... filhos) {
        VBox card = new VBox(12, filhos);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(20));
        return card;
    }

    public static VBox coluna(double espacamento, Node... filhos) {
        return new VBox(espacamento, filhos);
    }

    public static HBox linha(double espacamento, Node... filhos) {
        HBox box = new HBox(espacamento, filhos);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    // ---------- botões ----------

    private static Button botao(String texto, String classe, Runnable acao) {
        Button botao = new Button(texto);
        botao.getStyleClass().addAll("btn", classe);
        botao.setGraphicTextGap(8);
        botao.setMnemonicParsing(false);
        if (acao != null) botao.setOnAction(e -> acao.run());
        return botao;
    }

    public static Button primario(String texto, Runnable acao) {
        return botao(texto, "btn-primario", acao);
    }

    public static Button primario(String texto, Icone icone, Runnable acao) {
        Button botao = botao(texto, "btn-primario", acao);
        botao.setGraphic(Icones.criar(icone, 16, "#FFFFFF"));
        return botao;
    }

    public static Button secundario(String texto, Runnable acao) {
        return botao(texto, "btn-secundario", acao);
    }

    public static Button perigo(String texto, Runnable acao) {
        return botao(texto, "btn-perigo", acao);
    }

    public static Button acaoFinal(String texto, Runnable acao) {
        Button botao = botao(texto, "btn-final", acao);
        botao.setGraphic(Icones.criar(Icone.CHECK, 16, "#FFFFFF"));
        return botao;
    }

    public static Button escuro(String texto, Icone icone, Runnable acao) {
        Button botao = botao(texto, "btn-escuro", acao);
        botao.setGraphic(Icones.criar(icone, 16, "#FFFFFF"));
        return botao;
    }

    public static Button link(String texto, Runnable acao) {
        return botao(texto, "btn-texto", acao);
    }

    // ---------- status ----------

    public static HBox badge(String texto, Tipo tipo, Icone icone) {
        Label label = rotulo(texto, "badge-texto", "badge-texto-" + tipo.classeCss());
        HBox badge = new HBox(5, Icones.criar(icone, 12, tipo.cor()), label);
        badge.setAlignment(Pos.CENTER);
        badge.getStyleClass().addAll("badge", "badge-" + tipo.classeCss());
        badge.setMaxWidth(Region.USE_PREF_SIZE);
        badge.setMaxHeight(Region.USE_PREF_SIZE);
        return badge;
    }

    public static HBox badgeEstado(EstadoConsulta estado) {
        return switch (estado) {
            case AGENDADA -> badge("AGENDADA", Tipo.INFO, Icone.CALENDARIO);
            case REALIZADA -> badge("REALIZADA", Tipo.SUCESSO, Icone.CHECK);
            case CANCELADA -> badge("CANCELADA", Tipo.ERRO, Icone.X);
        };
    }

    public static HBox badgeSituacao(SituacaoPagamento situacao) {
        return situacao == SituacaoPagamento.PAGA
                ? badge("PAGA", Tipo.SUCESSO, Icone.CHECK)
                : badge("PENDENTE", Tipo.ALERTA, Icone.AMPULHETA);
    }

    public static HBox badgeEmEspera() {
        return badge("EM ESPERA", Tipo.ALERTA, Icone.AMPULHETA);
    }

    /** Pílula simples (planos aceitos, filtros). */
    public static Label chip(String texto, boolean destacado) {
        Label chip = rotulo(texto, "chip");
        if (destacado) chip.getStyleClass().add("chip-destaque");
        return chip;
    }

    // ---------- mensagens ----------

    public static HBox banner(Tipo tipo, String mensagem) {
        Label texto = corpoQuebrado(mensagem, "banner-texto", "banner-texto-" + tipo.classeCss());
        HBox.setHgrow(texto, Priority.ALWAYS);
        HBox banner = new HBox(10, Icones.criar(tipo.icone(), 18, tipo.cor()), texto);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().addAll("banner", "banner-" + tipo.classeCss());
        return banner;
    }

    public static VBox estadoVazio(Icone icone, String titulo, String texto) {
        VBox vazio = new VBox(8,
                Icones.criar(icone, 30, Cores.DESABILITADO),
                rotulo(titulo, "vazio-titulo"),
                corpoQuebrado(texto, "legenda"));
        vazio.setAlignment(Pos.CENTER);
        vazio.setPadding(new Insets(36, 20, 36, 20));
        vazio.getStyleClass().add("card");
        return vazio;
    }

    // ---------- avaliações ----------

    public static Node estrelas(double nota, double tamanho) {
        HBox caixa = new HBox(2);
        caixa.setAlignment(Pos.CENTER_LEFT);
        long cheias = Math.round(nota);
        for (int i = 1; i <= 5; i++) {
            caixa.getChildren().add(Icones.criar(Icone.ESTRELA, tamanho, i <= cheias ? Cores.ESTRELA : "#D3DCE1"));
        }
        return caixa;
    }

    // ---------- avatar e indicadores ----------

    public static StackPane avatar(String chaveCor, double tamanho) {
        String cor = Cores.AVATARES[Math.floorMod(chaveCor.hashCode(), Cores.AVATARES.length)];
        StackPane avatar = new StackPane();
        avatar.setStyle("-fx-background-color: " + cor + "; -fx-background-radius: 10;");
        avatar.setMinSize(tamanho, tamanho);
        avatar.setPrefSize(tamanho, tamanho);
        avatar.setMaxSize(tamanho, tamanho);

        Node silhueta = Icones.criar(Icone.PESSOA_PREENCHIDA, tamanho * 0.82, "#E3F1F6");
        StackPane.setAlignment(silhueta, Pos.BOTTOM_CENTER);
        avatar.getChildren().add(silhueta);

        Rectangle recorte = new Rectangle(tamanho, tamanho);
        recorte.setArcWidth(20);
        recorte.setArcHeight(20);
        avatar.setClip(recorte);
        return avatar;
    }

    public static StackPane iconeEmCaixa(Icone icone, String cor, double tamanhoCaixa) {
        StackPane caixa = new StackPane(Icones.criar(icone, tamanhoCaixa * 0.5, cor));
        caixa.getStyleClass().add("icone-caixa");
        caixa.setMinSize(tamanhoCaixa, tamanhoCaixa);
        caixa.setPrefSize(tamanhoCaixa, tamanhoCaixa);
        caixa.setMaxSize(tamanhoCaixa, tamanhoCaixa);
        return caixa;
    }

    public static HBox indicador(Icone icone, String corIcone, String valor, String legenda) {
        VBox textos = new VBox(2, rotulo(valor, "indicador-valor"), rotulo(legenda, "legenda"));
        textos.setAlignment(Pos.CENTER_LEFT);
        HBox indicador = new HBox(14, iconeEmCaixa(icone, corIcone, 48), textos);
        indicador.setAlignment(Pos.CENTER_LEFT);
        indicador.getStyleClass().add("card");
        indicador.setPadding(new Insets(16, 20, 16, 16));
        return indicador;
    }

    // ---------- modal ----------

    /** Cartão de modal: título, corpo e rodapé com os botões. */
    public static VBox cartaoModal(String titulo, double largura, Node corpo, Node... botoes) {
        HBox rodape = new HBox(12, botoes);
        rodape.setAlignment(Pos.CENTER_RIGHT);
        VBox modal = new VBox(16, rotulo(titulo, "modal-titulo"), corpo, rodape);
        modal.getStyleClass().add("modal");
        modal.setPadding(new Insets(24));
        modal.setMaxWidth(largura);
        modal.setPrefWidth(largura);
        modal.setMaxHeight(Region.USE_PREF_SIZE);
        return modal;
    }
}
