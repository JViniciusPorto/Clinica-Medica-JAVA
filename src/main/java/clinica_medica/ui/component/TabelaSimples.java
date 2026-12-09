package clinica_medica.ui.component;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/** Tabela leve (cabeçalho + linhas em GridPane) que aceita qualquer Node como célula (badges, botões...). */
public class TabelaSimples extends VBox {
    private final double[] larguras;

    public TabelaSimples(double[] largurasPercentuais, String... cabecalhos) {
        this.larguras = largurasPercentuais;
        getStyleClass().add("tabela");

        GridPane cabecalho = novaLinha();
        cabecalho.getStyleClass().add("tabela-cabecalho");
        for (int i = 0; i < cabecalhos.length; i++) {
            Label rotulo = new Label(cabecalhos[i]);
            rotulo.getStyleClass().add("tabela-cabecalho-texto");
            cabecalho.add(rotulo, i, 0);
        }
        getChildren().add(cabecalho);
    }

    private GridPane novaLinha() {
        GridPane grade = new GridPane();
        grade.setHgap(12);
        grade.setAlignment(Pos.CENTER_LEFT);
        for (double largura : larguras) {
            ColumnConstraints coluna = new ColumnConstraints();
            coluna.setPercentWidth(largura);
            grade.getColumnConstraints().add(coluna);
        }
        return grade;
    }

    public GridPane adicionarLinha(Node... celulas) {
        GridPane linha = novaLinha();
        linha.getStyleClass().add("tabela-linha");
        linha.setPadding(new Insets(12, 16, 12, 16));
        for (int i = 0; i < celulas.length; i++) {
            if (celulas[i] != null) {
                GridPane.setValignment(celulas[i], javafx.geometry.VPos.CENTER);
                linha.add(celulas[i], i, 0);
            }
        }
        getChildren().add(linha);
        return linha;
    }
}
