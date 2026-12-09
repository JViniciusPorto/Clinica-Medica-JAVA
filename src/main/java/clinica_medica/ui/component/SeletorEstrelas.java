package clinica_medica.ui.component;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import clinica_medica.ui.util.Cores;

/** Seletor interativo de 1 a 5 estrelas (as estrelas até a nota ficam douradas). */
public class SeletorEstrelas extends HBox {
    private final IntegerProperty nota = new SimpleIntegerProperty(0);

    public SeletorEstrelas(int notaInicial) {
        setSpacing(8);
        setAlignment(Pos.CENTER_LEFT);
        nota.set(notaInicial);
        nota.addListener((obs, antiga, nova) -> desenhar());
        desenhar();
    }

    private void desenhar() {
        getChildren().clear();
        for (int i = 1; i <= 5; i++) {
            final int valor = i;
            Node estrela = Icones.criar(Icone.ESTRELA, 34, i <= nota.get() ? Cores.ESTRELA : "#D3DCE1");
            estrela.setMouseTransparent(false);
            estrela.setCursor(Cursor.HAND);
            estrela.setOnMouseClicked(e -> nota.set(valor));
            getChildren().add(estrela);
        }
    }

    public int getNota() {
        return nota.get();
    }

    public IntegerProperty notaProperty() {
        return nota;
    }

    public static String descricao(int nota) {
        return switch (nota) {
            case 1 -> "Ruim";
            case 2 -> "Regular";
            case 3 -> "Bom";
            case 4 -> "Muito bom";
            case 5 -> "Excelente";
            default -> "Selecione uma nota";
        };
    }
}
