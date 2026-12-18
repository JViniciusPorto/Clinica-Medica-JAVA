package clinica_medica.ui.view;

import java.util.List;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.core.PainelEstatisticas;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Cores;
import clinica_medica.ui.util.Formatos;

/** Estatísticas da clínica (somente dados agregados, sem dados de pacientes). */
public class EstatisticasView {

    public Node construir(PainelEstatisticas p) {
        String melhor = p.melhorMedico() == null ? "—" : Formatos.tituloMedico(p.melhorMedico().medico());
        String melhorSub = p.melhorMedico() == null ? "Ainda sem avaliações"
                : Catalogo.rotulo(p.melhorMedico().medico().getEspecialidade()) + " · "
                + Formatos.nota(p.melhorMedico().media()) + " de 5";
        String esp = p.especialidadeMaisProcurada() == null ? "—" : p.especialidadeMaisProcurada();
        String espSub = p.especialidadeMaisProcurada() == null ? "Nenhuma consulta realizada"
                : p.consultasDaEspecialidade() + " consultas realizadas";

        HBox indicadores = new HBox(18,
                cartao(Icone.ESTRELA, Cores.ESTRELA, "Médico mais bem avaliado", melhor, melhorSub),
                cartao(Icone.CORACAO, Cores.ERRO, "Especialidade mais procurada", esp, espSub),
                cartao(Icone.CHECK, Cores.SUCESSO, "Consultas realizadas",
                        String.format("%,d", p.totalConsultasRealizadas()).replace(',', '.'), "em toda a clínica"),
                cartao(Icone.ESTRELA, Cores.ESTRELA, "Média geral das avaliações", Formatos.nota(p.mediaGeral()), "de 5 estrelas"));

        double maxConsultas = p.consultasPorMedico().stream().mapToDouble(PainelEstatisticas.Item::valor).max().orElse(1);
        VBox porMedico = grafico("Consultas realizadas por médico",
                "Total: " + p.totalConsultasRealizadas() + " consultas (valores no fim de cada barra)",
                p.consultasPorMedico(), Math.max(maxConsultas, 1), Cores.PRIMARIA);
        VBox medias = grafico("Média de avaliações por médico", "Escala de 0 a 5 estrelas",
                p.mediasPorMedico(), 5, Cores.MENTA);

        HBox graficos = new HBox(18, porMedico, medias);
        HBox.setHgrow(porMedico, Priority.ALWAYS);
        HBox.setHgrow(medias, Priority.ALWAYS);
        porMedico.setPrefWidth(10);
        medias.setPrefWidth(10);

        return new VBox(18, indicadores, graficos,
                Componentes.legenda("Somente indicadores agregados — sem dados de pacientes."));
    }

    private Node cartao(Icone icone, String cor, String titulo, String valor, String sub) {
        VBox textos = new VBox(3, Componentes.legenda(titulo), Componentes.rotulo(valor, "estatistica-valor"),
                Componentes.legenda(sub));
        textos.setMinWidth(0);
        textos.getChildren().forEach(n -> { if (n instanceof javafx.scene.control.Label l) { l.setWrapText(true); l.setMinWidth(0); } });
        HBox.setHgrow(textos, Priority.ALWAYS);
        HBox card = new HBox(12, Componentes.iconeEmCaixa(icone, cor, 40), textos);
        card.setMinWidth(0);
        card.setAlignment(Pos.TOP_LEFT);
        card.getStyleClass().add("card");
        card.setPadding(new javafx.geometry.Insets(16));
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setPrefWidth(10);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox grafico(String titulo, String sub, List<PainelEstatisticas.Item> itens, double maximo, String cor) {
        VBox caixa = Componentes.card(Componentes.rotulo(titulo, "titulo-card"), Componentes.legenda(sub));
        caixa.setSpacing(14);
        if (itens.isEmpty()) caixa.getChildren().add(Componentes.legenda("Sem dados para exibir."));
        for (PainelEstatisticas.Item item : itens) {
            Region preenchimento = new Region();
            preenchimento.setStyle("-fx-background-color: " + cor + "; -fx-background-radius: 6;");
            preenchimento.setMinHeight(14);
            preenchimento.setPrefHeight(14);
            Region trilho = new Region();
            trilho.getStyleClass().add("barra-trilho");
            StackPane barra = new StackPane(trilho, preenchimento);
            barra.setAlignment(Pos.CENTER_LEFT);
            trilho.setPrefHeight(14);
            trilho.setMaxHeight(14);
            preenchimento.setMaxHeight(14);
            double fracao = Math.max(0, Math.min(1, item.valor() / maximo));
            preenchimento.maxWidthProperty().bind(barra.widthProperty().multiply(fracao));
            preenchimento.prefWidthProperty().bind(barra.widthProperty().multiply(fracao));
            StackPane.setAlignment(preenchimento, Pos.CENTER_LEFT);
            HBox.setHgrow(barra, Priority.ALWAYS);

            var rotulo = Componentes.rotulo(item.rotulo(), "barra-rotulo");
            rotulo.setMinWidth(170);
            rotulo.setPrefWidth(170);
            var valor = Componentes.rotulo(item.texto(), "barra-valor");
            valor.setMinWidth(36);
            HBox linha = new HBox(12, rotulo, barra, valor);
            linha.setAlignment(Pos.CENTER_LEFT);
            caixa.getChildren().add(linha);
        }
        return caixa;
    }
}
