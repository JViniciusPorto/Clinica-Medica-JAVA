package clinica_medica.ui.view;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import clinica_medica.ui.component.Componentes;

/** Grade de 3 colunas com sintomas, diagnóstico, tratamento, medicamentos, exames e observações. */
public final class RegistroClinicoView {
    private RegistroClinicoView() {}

    public static Node grade(String sintomas, String diagnostico, String tratamento,
                             String medicamentos, String exames, String observacoes) {
        GridPane grade = new GridPane();
        grade.setHgap(12);
        grade.setVgap(12);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints coluna = new ColumnConstraints();
            coluna.setPercentWidth(33.3);
            grade.getColumnConstraints().add(coluna);
        }
        String[] titulos = {"SINTOMAS", "DIAGNÓSTICO", "TRATAMENTO SUGERIDO", "MEDICAMENTOS", "EXAMES SOLICITADOS", "OBSERVAÇÕES"};
        String[] textos = {sintomas, diagnostico, tratamento, medicamentos, exames, observacoes};
        for (int i = 0; i < 6; i++) {
            VBox caixa = new VBox(4, Componentes.rotulo(titulos[i], "secao-clinica-titulo"),
                    Componentes.corpoQuebrado(textos[i] == null ? "—" : textos[i], "secao-clinica-texto"));
            caixa.getStyleClass().add("secao-clinica");
            caixa.setPadding(new Insets(12));
            grade.add(caixa, i % 3, i / 3);
        }
        return grade;
    }
}
