package clinica_medica.ui.component;

import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.transform.Scale;

/** Fábrica de ícones: converte um {@link Icone} em um nó JavaFX do tamanho e cor pedidos. */
public final class Icones {
    private Icones() {}

    public static Node criar(Icone icone, double tamanho, String corHex) {
        SVGPath forma = new SVGPath();
        forma.setContent(icone.caminho());
        Color cor = Color.web(corHex);

        if (icone.preenchido()) {
            forma.setFill(cor);
            forma.setStroke(null);
        } else {
            forma.setFill(Color.TRANSPARENT);
            forma.setStroke(cor);
            forma.setStrokeWidth(1.9);
            forma.setStrokeLineCap(StrokeLineCap.ROUND);
            forma.setStrokeLineJoin(StrokeLineJoin.ROUND);
        }

        double escala = tamanho / 24.0;
        forma.getTransforms().add(new Scale(escala, escala, 0, 0));

        Pane caixa = new Pane(forma);
        caixa.setMinSize(tamanho, tamanho);
        caixa.setPrefSize(tamanho, tamanho);
        caixa.setMaxSize(tamanho, tamanho);
        caixa.setMouseTransparent(true);
        return caixa;
    }
}
