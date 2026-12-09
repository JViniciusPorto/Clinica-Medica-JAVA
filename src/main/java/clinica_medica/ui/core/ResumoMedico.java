package clinica_medica.ui.core;

import java.util.List;

import clinica_medica.model.Avaliacao;
import clinica_medica.model.Medico;

/**
 * Dados de apresentação de um médico. As avaliações são lidas das consultas
 * (AvaliacaoService), pois os médicos reconstruídos do arquivo não carregam a lista.
 */
public record ResumoMedico(Medico medico, double media, int totalAvaliacoes,
                           int consultasRealizadas, List<Avaliacao> avaliacoes) {
}
