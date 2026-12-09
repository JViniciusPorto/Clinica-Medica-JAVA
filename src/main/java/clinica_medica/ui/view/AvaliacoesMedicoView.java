package clinica_medica.ui.view;

import java.util.List;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import clinica_medica.model.Avaliacao;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.core.ResumoMedico;
import clinica_medica.ui.util.Cores;
import clinica_medica.ui.util.Formatos;

/** Avaliações recebidas pelo médico: média, distribuição por nota e lista recente. */
public class AvaliacoesMedicoView {

    public Node construir(ResumoMedico resumo) {
        VBox resumoBox = new VBox(8);
        resumoBox.setAlignment(Pos.TOP_CENTER);
        resumoBox.getChildren().addAll(Componentes.rotulo(Formatos.nota(resumo.media()), "nota-gigante"),
                Componentes.estrelas(resumo.media(), 24),
                Componentes.legenda(resumo.totalAvaliacoes() + " avaliações recebidas"));

        VBox distribuicao = new VBox(10);
        for (int nota = 5; nota >= 1; nota--) {
            final int n = nota;
            long quantidade = resumo.avaliacoes().stream().filter(a -> a.getNota() == n).count();
            double fracao = resumo.totalAvaliacoes() == 0 ? 0 : (double) quantidade / resumo.totalAvaliacoes();

            Region preenchimento = new Region();
            preenchimento.setStyle("-fx-background-color: " + Cores.ESTRELA + "; -fx-background-radius: 6;");
            preenchimento.setPrefHeight(12);
            preenchimento.setMaxHeight(12);
            Region trilho = new Region();
            trilho.getStyleClass().add("barra-trilho");
            trilho.setPrefHeight(12);
            trilho.setMaxHeight(12);
            StackPane barra = new StackPane(trilho, preenchimento);
            StackPane.setAlignment(preenchimento, Pos.CENTER_LEFT);
            preenchimento.maxWidthProperty().bind(barra.widthProperty().multiply(fracao));
            preenchimento.prefWidthProperty().bind(barra.widthProperty().multiply(fracao));
            HBox.setHgrow(barra, Priority.ALWAYS);

            HBox linha = new HBox(8, Componentes.rotulo(String.valueOf(n), "barra-rotulo"),
                    clinica_medica.ui.component.Icones.criar(Icone.ESTRELA, 14, Cores.ESTRELA), barra,
                    Componentes.rotulo(String.valueOf(quantidade), "barra-valor"));
            linha.setAlignment(Pos.CENTER_LEFT);
            distribuicao.getChildren().add(linha);
        }
        VBox esquerda = Componentes.card(resumoBox, distribuicao);
        esquerda.setSpacing(20);
        esquerda.setPrefWidth(380);
        esquerda.setMinWidth(380);
        esquerda.setMaxWidth(380);
        esquerda.setMaxHeight(Region.USE_PREF_SIZE);

        HBox cabecalho = new HBox(Componentes.secao("Avaliações recentes"), Componentes.espaco(),
                Componentes.chip("Mais recentes", true));
        cabecalho.setAlignment(Pos.CENTER_LEFT);
        VBox lista = new VBox(12, cabecalho);
        List<Avaliacao> recentes = resumo.avaliacoes();
        for (Avaliacao a : recentes) lista.getChildren().add(PerfilMedicoView.cardAvaliacao(a));
        if (recentes.isEmpty()) {
            lista.getChildren().add(Componentes.estadoVazio(Icone.ESTRELA, "Ainda sem avaliações",
                    "As avaliações dos pacientes atendidos aparecerão aqui."));
        }
        HBox.setHgrow(lista, Priority.ALWAYS);
        HBox tela = new HBox(20, esquerda, lista);
        tela.setAlignment(Pos.TOP_LEFT);
        return tela;
    }
}
