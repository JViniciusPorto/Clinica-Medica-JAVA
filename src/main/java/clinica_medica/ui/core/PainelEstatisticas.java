package clinica_medica.ui.core;

import java.util.List;

/** Resultado agregado exibido na tela de estatísticas (somente dados agregados). */
public record PainelEstatisticas(
        ResumoMedico melhorMedico,
        String especialidadeMaisProcurada,
        int consultasDaEspecialidade,
        int totalConsultasRealizadas,
        double mediaGeral,
        List<Item> consultasPorMedico,
        List<Item> mediasPorMedico) {

    /** Uma barra do gráfico: rótulo, valor numérico e texto exibido no fim da barra. */
    public record Item(String rotulo, double valor, String texto) {
    }
}
