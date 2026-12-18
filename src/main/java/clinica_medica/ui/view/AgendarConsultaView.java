package clinica_medica.ui.view;

import java.time.LocalDate;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.skin.DatePickerSkin;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import clinica_medica.model.Medico;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Formatos;

/** Agendamento por dia (sem horários): médico + calendário à esquerda, resumo e resultado à direita. */
public class AgendarConsultaView {
    public enum Situacao { VAGA, LOTADA, FILA, BLOQUEADO }

    public record Estado(Medico medico, LocalDate data, String planoTexto, Situacao situacao,
                         int ocupadas, int limite, int posicaoNaFila, String mensagem) {
    }

    private final ComboBox<Medico> medicos = new ComboBox<>();
    private final DatePicker data = new DatePicker(LocalDate.now());
    private final VBox resumo = new VBox(10);
    private DatePickerSkin skinCalendario;

    public Medico medicoSelecionado() {
        return medicos.getValue();
    }

    public LocalDate dataSelecionada() {
        return data.getValue();
    }

    public Node construir(List<Medico> lista, Medico inicial, Runnable aoMudarSelecao) {
        medicos.getItems().setAll(lista);
        medicos.setMaxWidth(Double.MAX_VALUE);
        medicos.setPromptText("Selecione um médico");
        var celula = new javafx.util.Callback<javafx.scene.control.ListView<Medico>, ListCell<Medico>>() {
            @Override
            public ListCell<Medico> call(javafx.scene.control.ListView<Medico> l) {
                return new ListCell<>() {
                    @Override
                    protected void updateItem(Medico m, boolean vazio) {
                        super.updateItem(m, vazio);
                        setText(vazio || m == null ? null
                                : Formatos.tituloMedico(m) + " · " + Catalogo.rotulo(m.getEspecialidade()));
                    }
                };
            }
        };
        medicos.setCellFactory(celula);
        medicos.setButtonCell(celula.call(null));
        if (inicial != null) {
            lista.stream().filter(m -> m.getCPF().equals(inicial.getCPF())).findFirst().ifPresent(medicos::setValue);
        }

        // calendário embutido (conteúdo do DatePicker), datas passadas desabilitadas
        data.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean vazio) {
                super.updateItem(item, vazio);
                setDisable(!vazio && item.isBefore(LocalDate.now()));
            }
        });
        skinCalendario = new DatePickerSkin(data);
        Node calendario = skinCalendario.getPopupContent();
        calendario.getStyleClass().add("calendario-embutido");
        VBox caixaCalendario = new VBox(calendario);
        caixaCalendario.setAlignment(Pos.CENTER);

        medicos.valueProperty().addListener((o, a, b) -> aoMudarSelecao.run());
        data.valueProperty().addListener((o, a, b) -> aoMudarSelecao.run());

        VBox esquerda = Componentes.card(
                Componentes.secao("1. Selecione o médico"),
                new VBox(6, Componentes.rotulo("Médico", "campo-rotulo"), medicos),
                Componentes.secao("2. Escolha a data desejada"),
                Componentes.legenda("O agendamento é por dia. Não é necessário escolher horário."),
                caixaCalendario,
                legendaCalendario());
        esquerda.setSpacing(14);
        HBox.setHgrow(esquerda, Priority.ALWAYS);
        esquerda.setPrefWidth(10);

        VBox direita = Componentes.card(Componentes.rotulo("Resumo da solicitação", "titulo-card"), resumo);
        direita.setPrefWidth(420);
        direita.setMinWidth(380);
        direita.setMaxWidth(440);
        direita.setMinHeight(Region.USE_PREF_SIZE);

        HBox tela = new HBox(20, esquerda, direita);
        tela.setAlignment(Pos.TOP_LEFT);
        return tela;
    }

    private Node legendaCalendario() {
        Region selecionada = new Region();
        selecionada.getStyleClass().add("legenda-quadro-selecionado");
        selecionada.setPrefSize(14, 14);
        Region hoje = new Region();
        hoje.getStyleClass().add("legenda-quadro-hoje");
        hoje.setPrefSize(14, 14);
        HBox legenda = new HBox(8, selecionada, Componentes.legenda("Data selecionada"), hoje,
                Componentes.legenda("Hoje"), Componentes.legenda("Cinza: datas passadas"));
        legenda.setAlignment(Pos.CENTER_LEFT);
        legenda.setSpacing(10);
        return legenda;
    }

    private Node linhaResumo(String rotulo, String valor) {
        VBox linha = new VBox(2, Componentes.legenda(rotulo), Componentes.rotulo(valor, "resumo-valor"));
        linha.getStyleClass().add("resumo-linha");
        linha.setPadding(new Insets(0, 0, 8, 0));
        return linha;
    }

    /** Redesenha o resumo conforme o estado calculado pelo controller (vaga, lotada, fila ou bloqueado). */
    public void mostrarEstado(Estado e, Runnable aoConfirmar, Runnable aoEntrarNaFila, String sucesso) {
        resumo.getChildren().clear();
        if (e == null) {
            resumo.getChildren().add(Componentes.banner(Tipo.INFO, "Selecione um médico e uma data para ver a disponibilidade."));
            return;
        }
        resumo.getChildren().addAll(
                linhaResumo("Médico", Formatos.tituloMedico(e.medico())),
                linhaResumo("Especialidade", Catalogo.rotulo(e.medico().getEspecialidade())),
                linhaResumo("Data", Formatos.dataComDiaSemana(e.data())),
                linhaResumo("Plano", e.planoTexto()));

        switch (e.situacao()) {
            case VAGA -> {
                resumo.getChildren().add(bloco(Tipo.SUCESSO, "Vaga disponível",
                        e.ocupadas() + " de " + e.limite() + " vagas ocupadas nesta data",
                        "A consulta será criada como AGENDADA."));
                if (sucesso != null) resumo.getChildren().add(Componentes.banner(Tipo.SUCESSO, sucesso));
                resumo.getChildren().add(botaoLargo(Componentes.acaoFinal("Confirmar agendamento", aoConfirmar)));
            }
            case LOTADA, FILA -> {
                if (e.situacao() == Situacao.LOTADA) {
                    resumo.getChildren().add(bloco(Tipo.ERRO, "Agenda lotada",
                            e.ocupadas() + " de " + e.limite() + " vagas ocupadas nesta data",
                            "Não é possível confirmar a consulta."));
                } else {
                    resumo.getChildren().add(bloco(Tipo.ALERTA, "Há pacientes na fila",
                            e.ocupadas() + " de " + e.limite() + " vagas ocupadas nesta data",
                            "Para respeitar a ordem de inscrição, você entra na lista de espera."));
                }
                resumo.getChildren().add(bloco(Tipo.ALERTA, "Lista de espera",
                        "Entre na fila deste médico para " + Formatos.data(e.data())
                                + ". Você será promovido(a) automaticamente se uma vaga for liberada.",
                        "Posição estimada: " + Formatos.ordinal(e.posicaoNaFila()) + "."));
                resumo.getChildren().add(Componentes.banner(Tipo.ALERTA,
                        "Atenção: estar na lista de espera NÃO é uma consulta confirmada."));
                if (sucesso != null) resumo.getChildren().add(Componentes.banner(Tipo.SUCESSO, sucesso));
                resumo.getChildren().add(botaoLargo(Componentes.escuro("Entrar na lista de espera", Icone.AMPULHETA, aoEntrarNaFila)));
            }
            case BLOQUEADO -> resumo.getChildren().add(sucesso != null
                    ? Componentes.banner(Tipo.SUCESSO, sucesso)
                    : Componentes.banner(Tipo.ERRO, e.mensagem()));
        }
    }

    private Node botaoLargo(javafx.scene.control.Button botao) {
        botao.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(botao, new Insets(8, 0, 0, 0));
        return botao;
    }

    private Node bloco(Tipo tipo, String titulo, String linha1, String linha2) {
        Label t = Componentes.rotulo(titulo, "bloco-titulo", "bloco-titulo-" + tipo.classeCss());
        VBox textos = new VBox(3, t, Componentes.corpoQuebrado(linha1, "bloco-texto"), Componentes.corpoQuebrado(linha2, "bloco-texto"));
        HBox.setHgrow(textos, Priority.ALWAYS);
        HBox bloco = new HBox(10, clinica_medica.ui.component.Icones.criar(
                tipo == Tipo.ALERTA && titulo.startsWith("Lista") ? Icone.AMPULHETA : tipo.icone(), 20, tipo.cor()), textos);
        bloco.getStyleClass().addAll("bloco", "bloco-" + tipo.classeCss());
        bloco.setPadding(new Insets(14));
        return bloco;
    }
}
