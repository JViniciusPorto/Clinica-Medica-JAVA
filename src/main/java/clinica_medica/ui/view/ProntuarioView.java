package clinica_medica.ui.view;

import java.math.BigDecimal;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import clinica_medica.model.RegistroClinico;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Icones;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.util.Cores;
import clinica_medica.ui.util.Formatos;

/** Prontuário do paciente: linha do tempo de consultas realizadas, com expandir/recolher. */
public class ProntuarioView {

    public record Item(RegistroClinico registro, String especialidade, BigDecimal valorExibido, String nota) {}

    public Node construir(List<Item> itens) {
        VBox tela = new VBox(16, Componentes.banner(Tipo.INFO,
                "Confidencial: este histórico é visível somente para você e para os médicos autorizados a atendê-la."),
                Componentes.secao("Histórico de consultas realizadas (" + itens.size() + ")"));

        if (itens.isEmpty()) {
            tela.getChildren().add(Componentes.estadoVazio(Icone.PRONTUARIO, "Seu prontuário está vazio",
                    "Os dados de cada consulta realizada serão registrados aqui."));
            return tela;
        }
        VBox linha = new VBox(14);
        for (int i = 0; i < itens.size(); i++) {
            linha.getChildren().add(cartao(itens.get(i), i == 0));
        }
        tela.getChildren().add(linha);
        return tela;
    }

    private Node cartao(Item item, boolean expandido) {
        RegistroClinico r = item.registro();

        Region ponto = new Region();
        ponto.getStyleClass().add(expandido ? "linha-tempo-ponto-ativo" : "linha-tempo-ponto");
        ponto.setMinSize(14, 14);
        ponto.setMaxSize(14, 14);

        VBox detalhes = new VBox(12, RegistroClinicoView.grade(r.getSintomas(), r.getDiagnostico(), r.getTratamento(),
                r.getMedicamentos(), r.getExames(), r.getObservacoes()),
                faixaValor(item));
        detalhes.setPadding(new Insets(12, 0, 0, 0));

        Button alternar = Componentes.link(expandido ? "Recolher" : "Expandir", null);
        HBox cabecalho = new HBox(14, Componentes.rotulo(Formatos.data(r.getData()), "prontuario-data"),
                Componentes.rotulo(r.getNomeMedico() + " · " + item.especialidade(), "medico-nome"),
                Componentes.espaco(), Componentes.badge("REALIZADA", Tipo.SUCESSO, Icone.CHECK), alternar);
        cabecalho.setAlignment(Pos.CENTER_LEFT);

        VBox conteudo = new VBox(cabecalho, detalhes);
        detalhes.setVisible(expandido);
        detalhes.setManaged(expandido);
        alternar.setOnAction(e -> {
            boolean mostrar = !detalhes.isVisible();
            detalhes.setVisible(mostrar);
            detalhes.setManaged(mostrar);
            alternar.setText(mostrar ? "Recolher" : "Expandir");
        });
        conteudo.getStyleClass().add("card");
        conteudo.setPadding(new Insets(16, 20, 16, 20));
        HBox.setHgrow(conteudo, Priority.ALWAYS);

        HBox linha = new HBox(14, new VBox(ponto), conteudo);
        ((VBox) linha.getChildren().get(0)).setPadding(new Insets(22, 0, 0, 0));
        return linha;
    }

    private Node faixaValor(Item item) {
        HBox faixa = new HBox(10, Icones.criar(Icone.CARTEIRA, 18, Cores.PRIMARIA),
                Componentes.legenda("Valor da consulta:"),
                Componentes.rotulo(Formatos.moeda(item.valorExibido()), "valor-destaque"),
                Componentes.legenda(item.nota() == null ? "" : "· " + item.nota()));
        faixa.setAlignment(Pos.CENTER_LEFT);
        faixa.getStyleClass().add("faixa-valor");
        faixa.setPadding(new Insets(12, 14, 12, 14));
        return faixa;
    }
}
