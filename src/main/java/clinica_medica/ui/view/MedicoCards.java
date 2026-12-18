package clinica_medica.ui.view;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.core.ResumoMedico;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Formatos;

/** Cards de médico reutilizados na página inicial, na pesquisa e no perfil. */
public final class MedicoCards {
    private MedicoCards() {}

    /** Estrelas + média e quantidade de avaliações ("4,8 · 128 avaliações"). */
    public static Node notaEQuantidade(ResumoMedico resumo, boolean mostrarTextoCompleto) {
        if (resumo.totalAvaliacoes() == 0) {
            HBox semNota = new HBox(8, Componentes.estrelas(0, 15), Componentes.legenda("Sem avaliações"));
            semNota.setAlignment(Pos.CENTER_LEFT);
            return semNota;
        }
        String quantidade = resumo.totalAvaliacoes() + (resumo.totalAvaliacoes() == 1 ? " avaliação" : " avaliações");
        HBox linha = new HBox(8, Componentes.estrelas(resumo.media(), 15),
                Componentes.rotulo(Formatos.nota(resumo.media()), "nota-valor"));
        if (mostrarTextoCompleto) linha.getChildren().add(Componentes.legenda("· " + quantidade));
        linha.setAlignment(Pos.CENTER_LEFT);
        return linha;
    }

    /** Card compacto (página inicial): avatar, nome, especialidade, nota e dois botões. */
    public static Node cardCompacto(ResumoMedico resumo, Runnable verPerfil, Runnable agendar) {
        Medico medico = resumo.medico();
        String quantidade = resumo.totalAvaliacoes() == 0 ? "Ainda sem avaliações"
                : resumo.totalAvaliacoes() + (resumo.totalAvaliacoes() == 1 ? " avaliação de paciente" : " avaliações de pacientes");

        VBox textos = new VBox(4,
                Componentes.rotulo(Formatos.tituloMedico(medico), "medico-nome"),
                Componentes.rotulo(Catalogo.rotulo(medico.getEspecialidade()), "medico-especialidade"),
                notaEQuantidade(resumo, false),
                Componentes.legenda(quantidade));
        HBox topo = new HBox(14, Componentes.avatar(medico.getCPF(), 78), textos);
        topo.setAlignment(Pos.CENTER_LEFT);

        HBox botoes = new HBox(10, Componentes.secundario("Ver perfil", verPerfil),
                Componentes.primario("Agendar consulta", agendar));
        for (Node botao : botoes.getChildren()) HBox.setHgrow(botao, Priority.ALWAYS);
        ((javafx.scene.control.Button) botoes.getChildren().get(0)).setMaxWidth(Double.MAX_VALUE);
        ((javafx.scene.control.Button) botoes.getChildren().get(1)).setMaxWidth(Double.MAX_VALUE);

        VBox card = Componentes.card(topo, botoes);
        card.setSpacing(14);
        return card;
    }

    /** Linha da pesquisa: dados, planos aceitos (o do paciente em destaque), valor particular e ações. */
    public static Node linhaBusca(ResumoMedico resumo, Paciente paciente, Runnable verPerfil, Runnable agendar) {
        Medico medico = resumo.medico();

        VBox identificacao = new VBox(4,
                Componentes.rotulo(Formatos.tituloMedico(medico), "medico-nome"),
                Componentes.rotulo(Catalogo.rotulo(medico.getEspecialidade()), "medico-especialidade"),
                notaEQuantidade(resumo, true));
        identificacao.setMinWidth(220);
        identificacao.setPrefWidth(260);

        VBox planos = new VBox(8, Componentes.legenda("Planos aceitos"), chipsDePlanos(medico, paciente.getPlanoSaude(), 3));
        planos.setPrefWidth(280);
        planos.setMinWidth(200);

        VBox valor = new VBox(6, Componentes.legenda("Consulta particular"),
                Componentes.rotulo(Formatos.moeda(medico.calcularValorConsulta()), "valor-destaque"));
        valor.setPrefWidth(130);

        HBox botoes = new HBox(10, Componentes.secundario("Ver perfil", verPerfil), Componentes.primario("Agendar", agendar));
        botoes.setAlignment(Pos.CENTER_RIGHT);

        HBox linha = new HBox(18, Componentes.avatar(medico.getCPF(), 62), identificacao, planos, valor,
                Componentes.espaco(), botoes);
        linha.setAlignment(Pos.CENTER_LEFT);
        linha.getStyleClass().add("card");
        linha.setPadding(new Insets(14, 20, 14, 16));
        return linha;
    }

    /** Pílulas dos planos aceitos (sem "Não tenho"); mostra até {@code limite} e resume o resto em "+N". */
    public static Node chipsDePlanos(Medico medico, PlanoSaude planoDoPaciente, int limite) {
        List<PlanoSaude> planos = new ArrayList<>(medico.getPlanosAceitos());
        planos.remove(PlanoSaude.NAO_TENHO);
        planos.sort((a, b) -> {
            if (a == planoDoPaciente) return -1;
            if (b == planoDoPaciente) return 1;
            return a.compareTo(b);
        });

        FlowPane caixa = new FlowPane(6, 6);
        if (planos.isEmpty()) {
            caixa.getChildren().add(Componentes.legenda("Somente particular"));
            return caixa;
        }
        for (int i = 0; i < planos.size() && i < limite; i++) {
            caixa.getChildren().add(Componentes.chip(Formatos.rotuloPlano(planos.get(i)), planos.get(i) == planoDoPaciente));
        }
        if (planos.size() > limite) {
            Label mais = Componentes.rotulo("+" + (planos.size() - limite), "chip-mais");
            caixa.getChildren().add(mais);
        }
        return caixa;
    }
}
