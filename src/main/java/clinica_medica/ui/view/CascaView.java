package clinica_medica.ui.view;

import java.util.List;
import java.util.function.Consumer;

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Icones;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.util.Cores;

/**
 * Casca da aplicação logada: menu lateral escuro (VBox) à esquerda, barra superior (HBox)
 * e conteúdo central em ScrollPane, tudo dentro de um BorderPane, como no guia de UI/UX.
 * Também hospeda a camada de modal (overlay) e os avisos rápidos (toasts).
 */
public class CascaView {

    public record ItemMenu(String chave, String rotulo, Icone icone) {
    }

    private final List<ItemMenu> itens;
    private final String rotuloArea;
    private final Consumer<String> aoSelecionar;
    private final Runnable aoSair;
    private final Runnable aoAbrirNotificacoes;

    private final StackPane raiz = new StackPane();
    private final VBox menu = new VBox(6);
    private final Label titulo = new Label();
    private final Label contadorSino = new Label();
    private final StackPane sinoComBadge = new StackPane();
    private final HBox usuarioBox = new HBox(12);
    private final VBox conteudo = new VBox();
    private final ScrollPane rolagem = new ScrollPane(conteudo);
    private final StackPane camadaModal = new StackPane();
    private final VBox camadaToasts = new VBox(10);

    private String chaveAtiva;

    public CascaView(List<ItemMenu> itens, String rotuloArea, Consumer<String> aoSelecionar,
                     Runnable aoSair, Runnable aoAbrirNotificacoes) {
        this.itens = itens;
        this.rotuloArea = rotuloArea;
        this.aoSelecionar = aoSelecionar;
        this.aoSair = aoSair;
        this.aoAbrirNotificacoes = aoAbrirNotificacoes;
        montar();
    }

    private void montar() {
        BorderPane layout = new BorderPane();
        layout.getStyleClass().add("tela-fundo");
        layout.setLeft(montarMenuLateral());

        VBox direita = new VBox(montarBarraSuperior(), rolagem);
        VBox.setVgrow(rolagem, Priority.ALWAYS);
        layout.setCenter(direita);

        conteudo.getStyleClass().add("conteudo");
        conteudo.setPadding(new Insets(24, 32, 32, 32));
        conteudo.setFillWidth(true);
        rolagem.setFitToWidth(true);
        rolagem.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rolagem.getStyleClass().add("conteudo-scroll");

        camadaModal.getStyleClass().add("scrim");
        camadaModal.setVisible(false);
        camadaModal.setAlignment(Pos.CENTER);

        camadaToasts.setAlignment(Pos.TOP_RIGHT);
        camadaToasts.setPickOnBounds(false);
        camadaToasts.setMouseTransparent(false);
        camadaToasts.setPadding(new Insets(80, 28, 0, 0));
        camadaToasts.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(camadaToasts, Pos.TOP_RIGHT);

        raiz.getChildren().addAll(layout, camadaModal, camadaToasts);
    }

    // ---------- menu lateral ----------

    private Node montarMenuLateral() {
        StackPane marca = new StackPane(Icones.criar(Icone.CRUZ, 20, "#FFFFFF"));
        marca.getStyleClass().add("logo-marca");
        marca.setMinSize(40, 40);
        marca.setMaxSize(40, 40);
        VBox nomes = new VBox(0, Componentes.rotulo("VidaPlena", "logo-nome"),
                Componentes.rotulo("CLÍNICA MÉDICA", "logo-sub"));
        HBox logo = new HBox(12, marca, nomes);
        logo.setAlignment(Pos.CENTER_LEFT);
        logo.setPadding(new Insets(4, 8, 22, 8));

        Region espaco = new Region();
        VBox.setVgrow(espaco, Priority.ALWAYS);

        Label area = Componentes.rotulo(rotuloArea, "menu-area");
        HBox sair = itemDeMenu("Sair", Icone.SAIR, false);
        sair.setOnMouseClicked(e -> aoSair.run());

        VBox lateral = new VBox(logo, menu, espaco, new Region(), area, sair);
        lateral.getStyleClass().add("sidebar");
        lateral.setPadding(new Insets(24, 16, 20, 16));
        lateral.setPrefWidth(250);
        lateral.setMinWidth(250);
        lateral.setMaxWidth(250);
        VBox.setMargin(area, new Insets(0, 0, 8, 8));
        return lateral;
    }

    private HBox itemDeMenu(String rotulo, Icone icone, boolean ativo) {
        Label texto = Componentes.rotulo(rotulo, ativo ? "menu-texto-ativo" : "menu-texto");
        HBox item = new HBox(14, Icones.criar(icone, 19, ativo ? "#FFFFFF" : "#B7D1DB"), texto);
        item.setAlignment(Pos.CENTER_LEFT);
        item.getStyleClass().add("menu-item");
        if (ativo) item.getStyleClass().add("menu-item-ativo");
        item.setCursor(Cursor.HAND);
        return item;
    }

    private void desenharMenu() {
        menu.getChildren().clear();
        for (ItemMenu item : itens) {
            HBox caixa = itemDeMenu(item.rotulo(), item.icone(), item.chave().equals(chaveAtiva));
            caixa.setOnMouseClicked(e -> aoSelecionar.accept(item.chave()));
            menu.getChildren().add(caixa);
        }
    }

    // ---------- barra superior ----------

    private Node montarBarraSuperior() {
        titulo.getStyleClass().add("topbar-titulo");

        contadorSino.getStyleClass().add("sino-contador");
        StackPane.setAlignment(contadorSino, Pos.TOP_RIGHT);
        sinoComBadge.getChildren().addAll(Icones.criar(Icone.SINO, 22, Cores.PRIMARIA_ESCURA), contadorSino);
        sinoComBadge.setCursor(Cursor.HAND);
        sinoComBadge.setPadding(new Insets(4, 6, 0, 0));
        sinoComBadge.setOnMouseClicked(e -> aoAbrirNotificacoes.run());
        definirNotificacoes(0);

        usuarioBox.setAlignment(Pos.CENTER_LEFT);

        HBox barra = new HBox(20, titulo, Componentes.espaco(), sinoComBadge, usuarioBox);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.getStyleClass().add("topbar");
        barra.setPadding(new Insets(0, 32, 0, 32));
        barra.setMinHeight(72);
        barra.setPrefHeight(72);
        return barra;
    }

    public void definirUsuario(String nome, String subtitulo) {
        VBox textos = new VBox(1, Componentes.rotulo(nome, "usuario-nome"), Componentes.rotulo(subtitulo, "usuario-sub"));
        textos.setAlignment(Pos.CENTER_LEFT);
        usuarioBox.getChildren().setAll(Componentes.avatar(nome, 42), textos);
    }

    public void definirNotificacoes(int naoLidas) {
        contadorSino.setText(String.valueOf(naoLidas));
        contadorSino.setVisible(naoLidas > 0);
        contadorSino.setManaged(naoLidas > 0);
    }

    // ---------- conteúdo ----------

    public void mostrar(String tituloTela, String chaveMenu, Node tela) {
        titulo.setText(tituloTela);
        chaveAtiva = chaveMenu;
        desenharMenu();
        conteudo.getChildren().setAll(tela);
        VBox.setVgrow(tela, Priority.ALWAYS);
        rolagem.setVvalue(0);
    }

    // ---------- modal e toasts ----------

    public void mostrarModal(Node cartao) {
        camadaModal.getChildren().setAll(cartao);
        camadaModal.setVisible(true);
    }

    public void fecharModal() {
        camadaModal.setVisible(false);
        camadaModal.getChildren().clear();
    }

    public void toast(Tipo tipo, String mensagem) {
        HBox aviso = Componentes.banner(tipo, mensagem);
        aviso.getStyleClass().add("toast");
        aviso.setMaxWidth(420);
        camadaToasts.getChildren().add(aviso);
        PauseTransition espera = new PauseTransition(Duration.seconds(5));
        espera.setOnFinished(e -> camadaToasts.getChildren().remove(aviso));
        aviso.setOnMouseClicked(e -> camadaToasts.getChildren().remove(aviso));
        espera.play();
    }

    public Parent raiz() {
        return raiz;
    }
}
