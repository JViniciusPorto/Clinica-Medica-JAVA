
package clinica_medica.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.Avaliacao;
import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.Usuario;
import clinica_medica.repository.ConsultaRepository;

public class AvaliacaoService {

    private final UsuarioService usuarioService;
    private final ConsultaRepository consultaRepository;

    public AvaliacaoService(UsuarioService usuarioService, ConsultaRepository consultaRepository) {
        this.usuarioService = Objects.requireNonNull(usuarioService, "UsuarioService não informado.");
        this.consultaRepository = Objects.requireNonNull(consultaRepository, "ConsultaRepository não informado.");
    }

    public void registrarAvaliacao(String cpfMedico, LocalDate data,String texto, int nota) {

        Usuario usuario = usuarioService.consultarUsuarioAutenticado();

        if (!(usuario instanceof Paciente paciente)) {
            throw new IllegalStateException("Somente pacientes podem registrar avaliações.");
        }

        Consulta consulta = consultaRepository.buscar(cpfMedico, paciente.getCPF(), data);

        if (consulta == null) {
            throw new DadosInvalidosException("Não foi encontrada uma consulta para os dados informados.");
        }

        if (!consulta.getPaciente().getCPF().equals(paciente.getCPF())) {
            throw new IllegalStateException("O paciente autenticado não corresponde ao paciente da consulta.");
        }

        if (consulta.getAvaliacao() != null) {
            throw new DadosInvalidosException("Esta consulta já possui uma avaliação.");
        }

        Avaliacao avaliacao = new Avaliacao(consulta, texto, nota);

        Medico medico = consulta.getMedico();

        medico.adicionarAvaliacao(avaliacao);

        try {
            consultaRepository.salvar(consulta);
        } catch (RuntimeException erro) {
            try {
                medico.reverterAdicaoAvaliacao(avaliacao);
            } catch (RuntimeException erroReversao) {
                erro.addSuppressed(erroReversao);
            }

            throw erro;
        }
    }

    public List<Avaliacao> consultarAvaliacoesPorMedico(String cpfMedico) {
        return consultaRepository.listarPorMedico(cpfMedico)
                .stream().map(Consulta::getAvaliacao)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(
                        avaliacao -> avaliacao.getConsulta().getData(),
                        Comparator.reverseOrder()
                )).toList();
    }

}
