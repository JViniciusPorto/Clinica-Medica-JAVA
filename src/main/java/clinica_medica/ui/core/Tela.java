package clinica_medica.ui.core;

import javafx.scene.Node;

/** Contrato de uma tela exibida dentro da casca (menu lateral + barra superior). */
public interface Tela {
    String titulo();

    /** Chave do item de menu que deve ficar ativo quando esta tela é exibida. */
    String chaveMenu();

    Node raiz();

    /** Chamado sempre que a tela passa a ser exibida. */
    default void aoExibir() {}
}
