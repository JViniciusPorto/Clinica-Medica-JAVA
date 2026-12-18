package clinica_medica.ui.view;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.TabelaSimples;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.util.Datas;
import clinica_medica.ui.util.Formatos;

/** Consultas do médico em um dia: progresso do limite, fila de atendimento e lista de espera. */
public class ConsultasMedicoView {
    private static final double[] LARGURAS = {8, 32, 18, 20, 22};

    public Node construir(Medico medico, LocalDate dia, List<Consulta> doDia, List<Paciente> espera,
                          Consumer<LocalDate> aoMudarDia, Consumer<Consulta> aoIniciar) {
        int limite = medico.getEspecialidade().limiteConsultas();
        long concluidas = doDia.stream().filter(c -> c.getEstado() == EstadoConsulta.REALIZADA).count();

        DatePicker seletor = new DatePicker(dia);
        seletor.setConverter(Datas.conversor());
        seletor.setEditable(false);
        seletor.valueProperty().addListener((o, a, nova) -> {
            if (nova != null) aoMudarDia.accept(nova);
        });
        seletor.setDayCellFactory(p -> new DateCell());

        ProgressBar progresso = new ProgressBar(limite == 0 ? 0 : Math.min(1.0, (double) concluidas / limite));
        progresso.setMaxWidth(Double.MAX_VALUE);
        progresso.getStyleClass().add(concluidas >= limite ? "progresso-cheio" : "progresso");
        HBox.setHgrow(progresso, Priority.ALWAYS);

        VBox titulo = new VBox(3, Componentes.rotulo("Atendimentos de " + Formatos.data(dia), "titulo-card"),
                Componentes.legenda("Limite diário da " + clinica_medica.ui.util.Catalogo.rotulo(medico.getEspecialidade())
                        + ": " + limite + " atendimentos"));
        VBox progressoBox = new VBox(4, new HBox(10, progresso, Componentes.rotulo(concluidas + " de " + limite, "progresso-texto")),
                Componentes.legenda("atendimentos concluídos"));
        HBox.setHgrow(progressoBox, Priority.ALWAYS);
        HBox cabecalho = new HBox(24, titulo, seletor, progressoBox);
        cabecalho.setAlignment(Pos.CENTER_LEFT);
        VBox cartaoCabecalho = Componentes.card(cabecalho);

        VBox tela = new VBox(18, cartaoCabecalho);

        if (doDia.isEmpty()) {
            tela.getChildren().add(Componentes.estadoVazio(Icone.CALENDARIO, "Nenhuma consulta nesta data",
                    "Escolha outra data para ver os atendimentos."));
        } else {
            TabelaSimples tabela = new TabelaSimples(LARGURAS, "ORDEM", "PACIENTE", "PLANO", "ESTADO", "AÇÃO");
            int ordem = 1;
            for (Consulta c : doDia) {
                Paciente p = c.getPaciente();
                VBox pessoa = new VBox(1, Componentes.rotulo(p.getNomeUsuario(), "tabela-nome"),
                        Componentes.legenda(p.calcularIdade() + " anos"));
                HBox celulaPaciente = new HBox(10, Componentes.avatar(p.getCPF(), 38), pessoa);
                celulaPaciente.setAlignment(Pos.CENTER_LEFT);

                Node acao = switch (c.getEstado()) {
                    case AGENDADA -> c.getData().equals(LocalDate.now())
                            ? Componentes.primario("Iniciar atendimento", () -> aoIniciar.accept(c))
                            : Componentes.rotulo(c.getData().isAfter(LocalDate.now())
                                    ? "Disponível em " + Formatos.data(c.getData())
                                    : "Data já passou", "tabela-texto");
                    case REALIZADA -> Componentes.rotulo("Atendimento concluído", "tabela-texto");
                    case CANCELADA -> Componentes.rotulo("—", "tabela-texto");
                };
                var linha = tabela.adicionarLinha(
                        Componentes.rotulo(c.getEstado() == EstadoConsulta.CANCELADA ? "—" : ordem + "º", "tabela-texto"),
                        celulaPaciente,
                        Componentes.rotulo(Formatos.planoDoUsuario(p.getPlanoSaude()).replace("Sem plano", "Particular"), "tabela-texto"),
                        Componentes.badgeEstado(c.getEstado()), acao);
                if (c.getEstado() == EstadoConsulta.AGENDADA && ordem == 1 + (int) concluidas) {
                    linha.getStyleClass().add("tabela-linha-destaque");
                }
                if (c.getEstado() != EstadoConsulta.CANCELADA) ordem++;
            }
            tela.getChildren().add(tabela);
        }

        tela.getChildren().add(Componentes.secao("Lista de espera para esta data (" + espera.size() + ")"));
        if (espera.isEmpty()) {
            tela.getChildren().add(Componentes.legenda("Nenhum paciente aguardando vaga nesta data."));
        } else {
            HBox cartoes = new HBox(16);
            int posicao = 1;
            for (Paciente p : espera) {
                Label pos = Componentes.rotulo(Formatos.ordinal(posicao++), "posicao-circulo");
                VBox textos = new VBox(2, Componentes.rotulo(p.getNomeUsuario(), "tabela-nome"),
                        Componentes.legenda("Plano: " + Formatos.planoDoUsuario(p.getPlanoSaude()).replace("Sem plano", "Particular")));
                HBox card = new HBox(14, pos, textos, Componentes.espaco(), Componentes.badgeEmEspera());
                card.setAlignment(Pos.CENTER_LEFT);
                card.getStyleClass().add("card");
                card.setPadding(new Insets(14, 18, 14, 16));
                HBox.setHgrow(card, Priority.ALWAYS);
                card.setPrefWidth(10);
                cartoes.getChildren().add(card);
            }
            tela.getChildren().add(cartoes);
            tela.getChildren().add(Componentes.banner(Tipo.INFO,
                    "Pacientes em espera só entram na lista ativa se uma vaga for liberada. Não há horários: o atendimento segue a ordem do dia."));
        }
        return tela;
    }
}
