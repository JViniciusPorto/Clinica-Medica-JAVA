package clinica_medica.ui.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import clinica_medica.model.Avaliacao;
import clinica_medica.model.Medico;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.core.ResumoMedico;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Cores;
import clinica_medica.ui.util.Formatos;

/** Perfil do médico: resumo à esquerda; valores, planos e avaliações recentes à direita. */
public class PerfilMedicoView {

    public Node construir(ResumoMedico resumo, PlanoSaude planoDoPaciente, Runnable aoAgendar, Runnable aoVoltar) {
        Medico medico = resumo.medico();

        VBox esquerda = new VBox(10);
        esquerda.setAlignment(Pos.TOP_CENTER);
        var avatar = Componentes.avatar(medico.getCPF(), 190);
        Node nota = MedicoCards.notaEQuantidade(resumo, true);
        ((HBox) nota).setAlignment(Pos.CENTER);
        Label nome = Componentes.rotulo(Formatos.tituloMedico(medico), "perfil-nome");
        Label especialidade = Componentes.rotulo(Catalogo.rotulo(medico.getEspecialidade()), "medico-especialidade");
        javafx.scene.control.Button agendar = Componentes.primario("Agendar consulta", Icone.CALENDARIO, aoAgendar);
        agendar.setMaxWidth(Double.MAX_VALUE);
        javafx.scene.control.Button voltar = Componentes.link("Voltar para a busca", aoVoltar);
        esquerda.getChildren().addAll(avatar, nome, especialidade, nota, new javafx.scene.layout.Region(), agendar, voltar);
        VBox.setMargin(agendar, new Insets(14, 0, 0, 0));
        VBox cartaoEsquerdo = Componentes.card(esquerda);
        cartaoEsquerdo.setPrefWidth(340);
        cartaoEsquerdo.setMinWidth(340);
        cartaoEsquerdo.setMaxWidth(340);
        cartaoEsquerdo.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);

        HBox indicadores = new HBox(16,
                pequeno(Icone.CARTEIRA, Formatos.moeda(medico.calcularValorConsulta()), "Valor da consulta particular"),
                pequeno(Icone.CALENDARIO, medico.getEspecialidade().limiteConsultas() + " consultas/dia", "Limite diário"),
                pequeno(Icone.CHECK, String.valueOf(resumo.consultasRealizadas()), "Consultas realizadas"));

        FlowPane planos = new FlowPane(8, 8);
        boolean aceito = false;
        for (PlanoSaude plano : medico.getPlanosAceitos().stream().filter(p -> p != PlanoSaude.NAO_TENHO).sorted().toList()) {
            planos.getChildren().add(Componentes.chip(Formatos.rotuloPlano(plano), plano == planoDoPaciente));
            if (plano == planoDoPaciente) aceito = true;
        }
        if (planos.getChildren().isEmpty()) planos.getChildren().add(Componentes.legenda("Somente atendimento particular"));
        HBox cabecalhoPlanos = new HBox(12, Componentes.rotulo("Planos de saúde aceitos", "titulo-card"), Componentes.espaco());
        if (planoDoPaciente != PlanoSaude.NAO_TENHO && aceito) {
            cabecalhoPlanos.getChildren().add(Componentes.rotulo("Seu plano é aceito", "texto-sucesso"));
        }
        VBox cartaoPlanos = Componentes.card(cabecalhoPlanos, planos);

        VBox avaliacoes = new VBox(12, Componentes.secao("Avaliações recentes"));
        for (Avaliacao avaliacao : resumo.avaliacoes().stream().limit(6).toList()) {
            avaliacoes.getChildren().add(cardAvaliacao(avaliacao));
        }
        if (resumo.avaliacoes().isEmpty()) {
            avaliacoes.getChildren().add(Componentes.estadoVazio(Icone.ESTRELA, "Ainda sem avaliações",
                    "Este médico ainda não recebeu avaliações."));
        }

        VBox direita = new VBox(16, indicadores, cartaoPlanos, avaliacoes);
        HBox.setHgrow(direita, Priority.ALWAYS);
        HBox tela = new HBox(20, cartaoEsquerdo, direita);
        tela.setAlignment(Pos.TOP_LEFT);
        return tela;
    }

    private Node pequeno(Icone icone, String valor, String legenda) {
        HBox card = Componentes.indicador(icone, Cores.PRIMARIA, valor, legenda);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setPrefWidth(10);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    /** Cards de avaliação mostram só nome abreviado e inicial do sobrenome. */
    public static Node cardAvaliacao(Avaliacao avaliacao) {
        String paciente = avaliacao.getConsulta().getPaciente().getNomeUsuario();
        VBox textos = new VBox(4, Componentes.rotulo(Formatos.nomeAbreviado(paciente), "medico-nome"),
                Componentes.estrelas(avaliacao.getNota(), 14),
                Componentes.corpoQuebrado(avaliacao.getTexto(), "texto-avaliacao"));
        HBox.setHgrow(textos, Priority.ALWAYS);
        Label data = Componentes.legenda("Consulta em " + Formatos.data(avaliacao.getConsulta().getData()));
        HBox card = new HBox(14, Componentes.avatar(avaliacao.getConsulta().getPaciente().getCPF(), 44), textos, data);
        card.setAlignment(Pos.TOP_LEFT);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(14, 18, 14, 14));
        return card;
    }
}
