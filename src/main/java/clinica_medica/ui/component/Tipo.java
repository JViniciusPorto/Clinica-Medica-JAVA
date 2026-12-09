package clinica_medica.ui.component;

import clinica_medica.ui.util.Cores;

/** Tipos de mensagem/estado do guia: sempre cor + ícone + texto. */
public enum Tipo {
    SUCESSO("sucesso", Icone.CHECK, Cores.SUCESSO),
    ALERTA("alerta", Icone.ALERTA, Cores.ALERTA),
    ERRO("erro", Icone.ALERTA, Cores.ERRO),
    INFO("info", Icone.INFO, Cores.INFO);

    private final String classeCss;
    private final Icone icone;
    private final String cor;

    Tipo(String classeCss, Icone icone, String cor) {
        this.classeCss = classeCss;
        this.icone = icone;
        this.cor = cor;
    }

    public String classeCss() {
        return classeCss;
    }

    public Icone icone() {
        return icone;
    }

    public String cor() {
        return cor;
    }
}
