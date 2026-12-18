package clinica_medica.ui.view;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import clinica_medica.model.Notificacao;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Icones;
import clinica_medica.ui.util.Cores;
import clinica_medica.ui.util.Formatos;

/** Caixa de entrada de notificações do paciente, agrupadas por data. */
public class NotificacoesView {

    public Node construir(List<Notificacao> exibidas, int naoLidas, boolean somenteNaoLidas,
                          Consumer<Boolean> aoFiltrar, Runnable aoMarcarTodas, Consumer<Notificacao> aoAbrir) {
        ToggleGroup grupo = new ToggleGroup();
        ToggleButton todas = filtro("Todas", !somenteNaoLidas, grupo, () -> aoFiltrar.accept(false));
        ToggleButton nao = filtro("Não lidas (" + naoLidas + ")", somenteNaoLidas, grupo, () -> aoFiltrar.accept(true));
        HBox barra = new HBox(10, todas, nao, Componentes.espaco(), Componentes.link("Marcar todas como lidas", aoMarcarTodas));
        barra.setAlignment(Pos.CENTER_LEFT);

        VBox tela = new VBox(14, barra);
        if (exibidas.isEmpty()) {
            tela.getChildren().add(Componentes.estadoVazio(Icone.SINO, "Nenhuma notificação",
                    somenteNaoLidas ? "Você não tem notificações não lidas." : "Quando algo mudar nas suas consultas, você será avisado(a) aqui."));
            return tela;
        }

        Map<String, List<Notificacao>> grupos = new LinkedHashMap<>();
        LocalDate hoje = LocalDate.now();
        for (Notificacao n : exibidas) {
            LocalDate dia = n.getCriadaEm().toLocalDate();
            String chave = dia.equals(hoje) ? "HOJE" : dia.equals(hoje.minusDays(1)) ? "ONTEM"
                    : !dia.isBefore(hoje.minusDays(7)) ? "ESTA SEMANA" : "ANTERIORES";
            grupos.computeIfAbsent(chave, k -> new java.util.ArrayList<>()).add(n);
        }
        grupos.forEach((titulo, lista) -> {
            tela.getChildren().add(Componentes.rotulo(titulo, "grupo-titulo"));
            for (Notificacao n : lista) tela.getChildren().add(item(n, aoAbrir));
        });
        return tela;
    }

    private ToggleButton filtro(String texto, boolean selecionado, ToggleGroup grupo, Runnable acao) {
        ToggleButton botao = new ToggleButton(texto);
        botao.getStyleClass().add("chip-filtro");
        botao.setToggleGroup(grupo);
        botao.setSelected(selecionado);
        botao.setOnAction(e -> acao.run());
        return botao;
    }

    private Node item(Notificacao n, Consumer<Notificacao> aoAbrir) {
        String mensagem = n.getMensagem();
        boolean promocao = mensagem.toLowerCase().contains("vaga foi liberada");
        String titulo = promocao ? "Você foi promovido(a) da lista de espera" : "Nova notificação";
        Icone icone = promocao ? Icone.USUARIOS : Icone.SINO;
        String cor = promocao ? Cores.SUCESSO : Cores.INFO;
        String fundo = promocao ? "icone-caixa-sucesso" : "icone-caixa";

        StackPane caixaIcone = Componentes.iconeEmCaixa(icone, cor, 44);
        caixaIcone.getStyleClass().add(fundo);

        LocalDateTime criada = n.getCriadaEm();
        String quando = criada.toLocalDate().isBefore(LocalDate.now().minusDays(1))
                ? Formatos.diaMes(criada) : Formatos.hora(criada);

        VBox textos = new VBox(3, Componentes.rotulo(titulo, "notificacao-titulo"),
                Componentes.corpoQuebrado(mensagem, "legenda"));
        HBox.setHgrow(textos, Priority.ALWAYS);

        VBox direita = new VBox(8, Componentes.legenda(quando));
        direita.setAlignment(Pos.TOP_RIGHT);
        if (!n.isLida()) {
            Region ponto = new Region();
            ponto.getStyleClass().add("ponto-nao-lida");
            ponto.setMinSize(9, 9);
            ponto.setMaxSize(9, 9);
            direita.getChildren().add(ponto);
        }

        HBox linha = new HBox(14, caixaIcone, textos, direita);
        linha.setAlignment(Pos.CENTER_LEFT);
        linha.getStyleClass().addAll("card", "notificacao");
        if (!n.isLida()) linha.getStyleClass().add("notificacao-nao-lida");
        linha.setPadding(new Insets(14, 18, 14, 16));
        linha.setCursor(Cursor.HAND);
        linha.setOnMouseClicked(e -> aoAbrir.accept(n));
        return linha;
    }

    /** Médicos não recebem notificações no sistema (elas são destinadas aos pacientes). */
    public Node vazioMedico() {
        return Componentes.estadoVazio(Icone.SINO, "Sem notificações por aqui",
                "As notificações do sistema (como a promoção da lista de espera) são destinadas aos pacientes. "
                        + "Acompanhe os seus atendimentos em \"Consultas\".");
    }

    @SuppressWarnings("unused")
    private Node icone() {
        return Icones.criar(Icone.SINO, 16, Cores.PRIMARIA);
    }
}
