package clinica_medica.ui.view;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import clinica_medica.model.Consulta;
import clinica_medica.model.ListaEspera;
import clinica_medica.model.Medico;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.ui.component.CampoForm;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.SeletorEstrelas;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Formatos;

/** Consultas do paciente em quatro abas (agendadas, lista de espera, realizadas, canceladas) e seus modais. */
public class MinhasConsultasView {

    public record CardAgendada(Consulta consulta, int posicaoNoDia) {}
    public record CardEspera(ListaEspera fila, int posicao) {}
    public record CardRealizada(Consulta consulta, BigDecimal valorExibido, boolean coberto) {}

    public record Dados(List<CardAgendada> agendadas, List<CardEspera> espera,
                        List<CardRealizada> realizadas, List<Consulta> canceladas) {}

    public record Acoes(Consumer<Integer> trocarAba, Consumer<Consulta> cancelar, Consumer<Consulta> detalhes,
                        Consumer<Consulta> avaliar) {}

    public Node construir(Dados d, int abaAtual, Acoes acoes) {
        HBox abas = new HBox(8);
        ToggleGroup grupo = new ToggleGroup();
        String[] nomes = {"Agendadas (" + d.agendadas().size() + ")", "Em lista de espera (" + d.espera().size() + ")",
                "Realizadas (" + d.realizadas().size() + ")", "Canceladas (" + d.canceladas().size() + ")"};
        for (int i = 0; i < nomes.length; i++) {
            final int indice = i;
            ToggleButton aba = new ToggleButton(nomes[i]);
            aba.getStyleClass().add("aba");
            aba.setToggleGroup(grupo);
            aba.setSelected(i == abaAtual);
            aba.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(aba, Priority.ALWAYS);
            aba.setOnAction(e -> acoes.trocarAba().accept(indice));
            abas.getChildren().add(aba);
        }
        abas.getStyleClass().add("abas");

        VBox conteudo = new VBox(14);
        switch (abaAtual) {
            case 0 -> agendadas(conteudo, d, acoes);
            case 1 -> espera(conteudo, d);
            case 2 -> realizadas(conteudo, d, acoes);
            default -> canceladas(conteudo, d);
        }
        return new VBox(16, abas, conteudo);
    }

    // ---------- abas ----------

    private void agendadas(VBox caixa, Dados d, Acoes acoes) {
        for (CardAgendada item : d.agendadas()) {
            Consulta c = item.consulta();
            Button cancelar = Componentes.perigo("Cancelar consulta", () -> acoes.cancelar().accept(c));
            caixa.getChildren().add(cardBase(c.getMedico(), c, "Você é a " + Formatos.ordinal(item.posicaoNoDia())
                    + " na ordem de atendimento do dia · sem horário definido", Componentes.badgeEstado(c.getEstado()), cancelar));
        }
        if (d.agendadas().isEmpty()) {
            caixa.getChildren().add(Componentes.estadoVazio(Icone.CALENDARIO, "Nenhuma consulta agendada",
                    "Use \"Agendar consulta\" para marcar uma nova consulta."));
        } else {
            caixa.getChildren().add(Componentes.banner(Tipo.INFO, "Apenas consultas AGENDADAS ainda não realizadas podem ser canceladas. "
                    + "Ao cancelar, a vaga é liberada e o primeiro da lista de espera é promovido."));
        }
    }

    private void espera(VBox caixa, Dados d) {
        for (CardEspera item : d.espera()) {
            Medico m = item.fila().getMedico();
            Label posicao = Componentes.rotulo("Posição atual na fila: " + Formatos.ordinal(item.posicao()), "posicao-fila");
            caixa.getChildren().add(cardBase(m, null, "Fila específica deste médico e desta data · "
                    + Formatos.dataComDiaSemana(item.fila().getData()), Componentes.badgeEmEspera(), posicao,
                    item.fila().getData()));
        }
        if (d.espera().isEmpty()) {
            caixa.getChildren().add(Componentes.estadoVazio(Icone.AMPULHETA, "Você não está em nenhuma lista de espera",
                    "Quando a agenda de um médico estiver lotada, você poderá entrar na fila."));
        } else {
            caixa.getChildren().add(Componentes.banner(Tipo.ALERTA,
                    "Estar na lista de espera NÃO é uma consulta confirmada. Você será avisado(a) em Notificações se uma vaga for liberada."));
        }
    }

    private void realizadas(VBox caixa, Dados d, Acoes acoes) {
        for (CardRealizada item : d.realizadas()) {
            Consulta c = item.consulta();
            String info = c.getDiagnostico() + " · Valor: " + Formatos.moeda(item.valorExibido())
                    + (item.coberto() ? " (coberto pelo plano)" : "");
            Button detalhes = Componentes.secundario("Ver detalhes", () -> acoes.detalhes().accept(c));
            Node acao;
            if (c.getAvaliacao() == null) {
                acao = new HBox(10, detalhes, Componentes.primario("Avaliar consulta", () -> acoes.avaliar().accept(c)));
            } else {
                Label avaliada = Componentes.rotulo("Avaliada: " + c.getAvaliacao().getNota()
                        + (c.getAvaliacao().getNota() == 1 ? " estrela" : " estrelas"), "texto-sucesso");
                acao = new HBox(14, avaliada, detalhes);
            }
            ((HBox) acao).setAlignment(Pos.CENTER_RIGHT);
            caixa.getChildren().add(cardBase(c.getMedico(), c, info, Componentes.badgeEstado(c.getEstado()), acao));
        }
        if (d.realizadas().isEmpty()) {
            caixa.getChildren().add(Componentes.estadoVazio(Icone.CHECK, "Nenhuma consulta realizada",
                    "As consultas atendidas aparecerão aqui, com a opção de avaliar o atendimento."));
        }
    }

    private void canceladas(VBox caixa, Dados d) {
        for (Consulta c : d.canceladas()) {
            Button desabilitado = Componentes.perigo("Cancelar consulta", null);
            desabilitado.setDisable(true);
            caixa.getChildren().add(cardBase(c.getMedico(), c, "Consulta cancelada · a vaga foi liberada",
                    Componentes.badgeEstado(c.getEstado()), desabilitado));
        }
        if (d.canceladas().isEmpty()) {
            caixa.getChildren().add(Componentes.estadoVazio(Icone.X, "Nenhuma consulta cancelada", "Você não cancelou nenhuma consulta."));
        } else {
            caixa.getChildren().add(Componentes.banner(Tipo.ALERTA,
                    "Consultas canceladas ficam apenas para consulta. Elas não podem ser realizadas nem canceladas novamente."));
        }
    }

    private Node cardBase(Medico medico, Consulta consulta, String info, Node badge, Node acao) {
        return cardBase(medico, consulta, info, badge, acao, consulta == null ? null : consulta.getData());
    }

    private Node cardBase(Medico medico, Consulta consulta, String info, Node badge, Node acao, java.time.LocalDate data) {
        VBox textos = new VBox(3, Componentes.rotulo(Formatos.tituloMedico(medico), "medico-nome"),
                Componentes.rotulo(Catalogo.rotulo(medico.getEspecialidade()), "medico-especialidade"),
                InicioPacienteView.dataComIcone(data), Componentes.corpoQuebrado(info, "legenda"));
        VBox direita = new VBox(10, badge, acao);
        direita.setAlignment(Pos.CENTER_RIGHT);
        HBox card = new HBox(16, Componentes.avatar(medico.getCPF(), 56), textos, Componentes.espaco(), direita);
        card.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(textos, Priority.SOMETIMES);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(16, 20, 16, 16));
        return card;
    }

    // ---------- modais ----------

    public Node modalCancelar(Runnable aoManter, Runnable aoConfirmar) {
        return Componentes.cartaoModal("Cancelar consulta?", 460,
                Componentes.corpoQuebrado("A vaga será liberada e o primeiro da lista de espera será promovido.", "legenda"),
                Componentes.secundario("Manter consulta", aoManter), Componentes.perigo("Cancelar consulta", aoConfirmar));
    }

    public Node modalDetalhes(Consulta c, BigDecimal valorExibido, boolean coberto, Runnable aoFechar) {
        VBox corpo = new VBox(14,
                Componentes.legenda(Formatos.tituloMedico(c.getMedico()) + " · " + Catalogo.rotulo(c.getMedico().getEspecialidade())
                        + " · " + Formatos.data(c.getData())),
                RegistroClinicoView.grade(c.getSintomas(), c.getDiagnostico(), c.getTratamento(),
                        c.getMedicamentos(), c.getExames(), c.getObservacoes()),
                Componentes.legenda("Valor da consulta: " + Formatos.moeda(valorExibido) + (coberto ? " · coberto pelo plano" : "")));
        return Componentes.cartaoModal("Detalhes da consulta", 820, corpo, Componentes.secundario("Fechar", aoFechar));
    }

    /** Modal de avaliação; {@code aoEnviar} devolve uma mensagem de erro (modal continua aberto) ou null. */
    public Node modalAvaliar(Consulta c, BiFunction<Integer, String, String> aoEnviar, Runnable aoCancelar) {
        Medico m = c.getMedico();
        HBox identificacao = new HBox(14, Componentes.avatar(m.getCPF(), 50),
                new VBox(2, Componentes.rotulo(Formatos.tituloMedico(m), "medico-nome"),
                        Componentes.legenda(Catalogo.rotulo(m.getEspecialidade()) + " · Consulta de " + Formatos.data(c.getData()))));
        identificacao.setAlignment(Pos.CENTER_LEFT);
        identificacao.getStyleClass().add("faixa-medico");
        identificacao.setPadding(new Insets(12));

        SeletorEstrelas estrelas = new SeletorEstrelas(0);
        Label descricao = Componentes.rotulo(SeletorEstrelas.descricao(0), "nota-descricao");
        estrelas.notaProperty().addListener((o, a, nota) ->
                descricao.setText(nota.intValue() + " de 5 · " + SeletorEstrelas.descricao(nota.intValue())));
        HBox linhaEstrelas = new HBox(18, estrelas, descricao);
        linhaEstrelas.setAlignment(Pos.CENTER_LEFT);
        CampoForm campoNota = new CampoForm("Como foi o atendimento?", linhaEstrelas);

        TextArea texto = new TextArea();
        texto.setPromptText("Conte como foi o atendimento...");
        texto.setWrapText(true);
        texto.setPrefRowCount(4);
        texto.setTextFormatter(new javafx.scene.control.TextFormatter<String>(ch ->
                ch.getControlNewText().length() <= 500 ? ch : null));
        Label contador = Componentes.legenda("0/500");
        texto.textProperty().addListener((o, a, b) -> contador.setText(b.length() + "/500"));
        contador.setMaxWidth(Double.MAX_VALUE);
        contador.setAlignment(Pos.CENTER_RIGHT);
        CampoForm campoTexto = new CampoForm("Comentário (obrigatório)", new VBox(4, texto, contador));

        Button enviar = Componentes.primario("Enviar avaliação", Icone.ESTRELA, null);
        enviar.setOnAction(e -> {
            campoNota.limparErro();
            campoTexto.limparErro();
            boolean valido = true;
            if (estrelas.getNota() < 1) {
                campoNota.mostrarErro("Escolha de 1 a 5 estrelas.");
                valido = false;
            }
            if (texto.getText().isBlank()) {
                campoTexto.mostrarErro("Escreva um comentário sobre o atendimento.");
                valido = false;
            }
            if (!valido) return;
            String erro = aoEnviar.apply(estrelas.getNota(), texto.getText());
            if (erro != null) campoTexto.mostrarErro(erro);
        });

        VBox corpo = new VBox(14, identificacao, campoNota, campoTexto);
        return Componentes.cartaoModal("Avaliar consulta", 560, corpo, Componentes.secundario("Cancelar", aoCancelar), enviar);
    }
}
