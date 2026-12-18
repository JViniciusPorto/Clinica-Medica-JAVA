package clinica_medica.ui.component;

/**
 * Ícones de traço (24x24, cantos arredondados, no estilo Feather) escritos como
 * caminhos SVG, para não depender de bibliotecas externas no pom.
 */
public enum Icone {
    HOME("M3 11 L12 3 L21 11 M5 9.5 V20 H19 V9.5 M10 20 V14 H14 V20", false),
    BUSCAR("M4 11 a7 7 0 1 0 14 0 a7 7 0 1 0 -14 0 M16.5 16.5 L21 21", false),
    MAIS("M12 5 V19 M5 12 H19", false),
    CALENDARIO("M4 6 H20 V20 H4 Z M4 10.5 H20 M8 3 V7 M16 3 V7", false),
    PRONTUARIO("M6 3 H14 L19 8 V21 H6 Z M14 3 V8 H19 M9 13 H16 M9 17 H16", false),
    CARTEIRA("M3 7 H20 V19 H3 Z M3 7 L16 4 V7 M15 13 H20", false),
    SINO("M6 16 V11 a6 6 0 0 1 12 0 V16 L20 18 H4 Z M10 21 H14", false),
    GRAFICO("M5 20 V12 M12 20 V5 M19 20 V9", false),
    USUARIO("M5 21 a7 7 0 0 1 14 0 M8 8 a4 4 0 1 0 8 0 a4 4 0 1 0 -8 0", false),
    USUARIOS("M2 20 a5 5 0 0 1 10 0 M4.5 8 a3 3 0 1 0 6 0 a3 3 0 1 0 -6 0 M14 14 a5 5 0 0 1 8 5 M14 5.2 a3 3 0 0 1 0 5.6", false),
    SAIR("M9 4 H4 V20 H9 M15 8 L20 12 L15 16 M20 12 H9", false),
    CHECK("M5 12.5 L10 17.5 L19 7", false),
    X("M6 6 L18 18 M18 6 L6 18", false),
    ALERTA("M12 4 L21 20 H3 Z M12 10 V14 M12 17 V17.4", false),
    INFO("M3 12 a9 9 0 1 0 18 0 a9 9 0 1 0 -18 0 M12 11 V16 M12 8 V8.4", false),
    AMPULHETA("M6 3 H18 M6 21 H18 M7 3 V8 L12 12 L7 16 V21 M17 3 V8 L12 12 L17 16 V21", false),
    ESTRELA("M12 2 L14.9 8.6 L22 9.3 L16.6 14 L18.2 21 L12 17.3 L5.8 21 L7.4 14 L2 9.3 L9.1 8.6 Z", true),
    OLHO("M2 12 C5 6 19 6 22 12 C19 18 5 18 2 12 Z M9 12 a3 3 0 1 0 6 0 a3 3 0 1 0 -6 0", false),
    CADEADO("M6 11 H18 V20 H6 Z M8 11 V8 a4 4 0 0 1 8 0 V11", false),
    EMAIL("M3 6 H21 V18 H3 Z M3 7 L12 13 L21 7", false),
    TELEFONE("M8 3 H16 V21 H8 Z M11 18 H13", false),
    CORACAO("M12 20 C4 14 3 9 6 6.5 C8.5 4.5 11 6 12 8 C13 6 15.5 4.5 18 6.5 C21 9 20 14 12 20 Z", false),
    GOTA("M12 3 C16 8 18 11 18 14 a6 6 0 0 1 -12 0 C6 11 8 8 12 3 Z", false),
    CARINHA("M4 12 a8 8 0 1 0 16 0 a8 8 0 1 0 -16 0 M9 10 V10.4 M15 10 V10.4 M9 15 Q12 17.5 15 15", false),
    RADIOGRAFIA("M4 5 H20 V19 H4 Z M4 10 H20 M4 14.5 H20", false),
    ESTETOSCOPIO("M6 3 V10 a4 4 0 0 0 8 0 V3 M10 14 V16 a5 5 0 0 0 10 0 V13 M18 11 a2 2 0 1 0 4 0 a2 2 0 1 0 -4 0", false),
    PESSOA_PREENCHIDA("M12 12 a4.2 4.2 0 1 0 0 -8.4 a4.2 4.2 0 1 0 0 8.4 Z M2.5 24 a9.5 9.5 0 0 1 19 0 Z", true),
    CRUZ("M9 3 H15 V9 H21 V15 H15 V21 H9 V15 H3 V9 H9 Z", true),
    SETA_ESQUERDA("M15 5 L8 12 L15 19", false),
    SETA_DIREITA("M9 5 L16 12 L9 19", false),
    CHEVRON_BAIXO("M5 9 L12 16 L19 9", false);

    private final String caminho;
    private final boolean preenchido;

    Icone(String caminho, boolean preenchido) {
        this.caminho = caminho;
        this.preenchido = preenchido;
    }

    public String caminho() {
        return caminho;
    }

    public boolean preenchido() {
        return preenchido;
    }
}
