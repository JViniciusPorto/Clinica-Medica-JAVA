package clinica_medica.ui.view;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import clinica_medica.model.Consulta;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.util.Cores;
import clinica_medica.ui.util.Formatos;

/** Página inicial do médico: indicadores, próximos pacientes do dia e consultas realizadas por mês. */
public class InicioMedicoView {

    public record Mes(String rotulo, int total, boolean atual) {}

    public record Dados(String saudacao, String subtitulo, int realizadas, int agendadas, int naEspera, double media,
                        List<Consulta> doDia, List<Mes> meses, int totalMeses) {}

    public Node construir(Dados d, Consumer<Consulta> aoIniciar, Runnable aoIrParaConsultas) {
        VBox saudacao = new VBox(4, Componentes.rotulo(d.saudacao(), "titulo-grande"), Componentes.legenda(d.subtitulo()));

        HBox indicadores = new HBox(18,
                indicador(Icone.CHECK, Cores.SUCESSO, String.valueOf(d.realizadas()), "Consultas realizadas"),
                indicador(Icone.CALENDARIO, Cores.INFO, String.valueOf(d.agendadas()), "Consultas agendadas"),
                indicador(Icone.AMPULHETA, Cores.ALERTA, String.valueOf(d.naEspera()), "Pacientes na lista de espera"),
                indicador(Icone.ESTRELA, Cores.ESTRELA, Formatos.nota(d.media()), "Média de avaliações"));

        // próximos pacientes
        VBox lista = new VBox(10);
        HBox cabecalho = new HBox(Componentes.rotulo("Próximos pacientes", "titulo-card"), Componentes.espaco(),
                Componentes.link("Ver todos", aoIrParaConsultas));
        lista.getChildren().add(cabecalho);
        int ordem = 1;
        long concluidas = d.doDia().stream().filter(c -> c.getEstado() == EstadoConsulta.REALIZADA).count();
        for (Consulta c : d.doDia()) {
            if (c.getEstado() == EstadoConsulta.CANCELADA) continue;
            lista.getChildren().add(linhaPaciente(ordem++, c, aoIniciar, c.getEstado() == EstadoConsulta.AGENDADA && ordem - 1 == 1 + (int) concluidas));
        }
        if (ordem == 1) lista.getChildren().add(Componentes.legenda("Nenhum paciente agendado para hoje."));
        lista.getChildren().add(Componentes.primario("Ir para a área de consultas", Icone.CALENDARIO, aoIrParaConsultas));
        ((javafx.scene.control.Button) lista.getChildren().get(lista.getChildren().size() - 1)).setMaxWidth(Double.MAX_VALUE);
        VBox cartaoLista = Componentes.card(lista);
        HBox.setHgrow(cartaoLista, Priority.ALWAYS);
        cartaoLista.setPrefWidth(10);

        VBox cartaoGrafico = grafico(d);
        HBox.setHgrow(cartaoGrafico, Priority.ALWAYS);
        cartaoGrafico.setPrefWidth(10);

        return new VBox(18, saudacao, indicadores, new HBox(18, cartaoLista, cartaoGrafico));
    }

    private Node indicador(Icone icone, String cor, String valor, String legenda) {
        HBox card = Componentes.indicador(icone, cor, valor, legenda);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setPrefWidth(10);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private Node linhaPaciente(int ordem, Consulta c, Consumer<Consulta> aoIniciar, boolean proximo) {
        Label numero = Componentes.rotulo(String.valueOf(ordem), "posicao-circulo-escuro");
        VBox textos = new VBox(1, Componentes.rotulo(c.getPaciente().getNomeUsuario(), "tabela-nome"),
                Componentes.legenda("Plano: " + Formatos.planoDoUsuario(c.getPaciente().getPlanoSaude()).replace("Sem plano", "Particular")));
        HBox linha = new HBox(14, numero, textos, Componentes.espaco(), Componentes.badgeEstado(c.getEstado()));
        if (c.getEstado() == EstadoConsulta.AGENDADA && proximo) {
            linha.getChildren().add(Componentes.primario("Iniciar", () -> aoIniciar.accept(c)));
        }
        linha.setAlignment(Pos.CENTER_LEFT);
        linha.getStyleClass().add(c.getEstado() == EstadoConsulta.REALIZADA ? "linha-paciente-ok" : "linha-paciente");
        linha.setPadding(new Insets(10, 14, 10, 14));
        return linha;
    }

    private VBox grafico(Dados d) {
        int maximo = d.meses().stream().mapToInt(Mes::total).max().orElse(1);
        HBox barras = new HBox(18);
        barras.setAlignment(Pos.BOTTOM_CENTER);
        for (Mes mes : d.meses()) {
            Region barra = new Region();
            barra.setPrefHeight(Math.max(4, 190.0 * mes.total() / Math.max(1, maximo)));
            barra.setMinHeight(Region.USE_PREF_SIZE);
            barra.setMaxHeight(Region.USE_PREF_SIZE);
            barra.getStyleClass().add(mes.atual() ? "barra-mes-atual" : "barra-mes");
            barra.setMaxWidth(46);
            VBox coluna = new VBox(6, Componentes.rotulo(String.valueOf(mes.total()), "barra-valor"), barra,
                    Componentes.legenda(mes.rotulo()));
            coluna.setAlignment(Pos.BOTTOM_CENTER);
            HBox.setHgrow(coluna, Priority.ALWAYS);
            barras.getChildren().add(coluna);
        }
        StackPane area = new StackPane(barras);
        area.setMinHeight(250);
        return Componentes.card(Componentes.rotulo("Consultas realizadas por mês", "titulo-card"),
                Componentes.legenda("Total de " + d.totalMeses() + " consultas realizadas no período"), area);
    }

    static LocalDate hoje() {
        return LocalDate.now();
    }
}
