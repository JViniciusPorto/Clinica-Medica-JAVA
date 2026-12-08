package clinica_medica.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import clinica_medica.model.Avaliacao;
import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.Usuario;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.Especialidade;
import clinica_medica.repository.ConsultaRepository;
import clinica_medica.repository.UsuarioRepository;

public class EstatisticasService {
    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;
    private final ConsultaRepository consultaRepository;

    public EstatisticasService(UsuarioService usuarioService, UsuarioRepository usuarioRepository,ConsultaRepository consultaRepository) {
        this.usuarioService = Objects.requireNonNull(usuarioService,"O serviço de usuários não foi informado.");
        this.usuarioRepository = Objects.requireNonNull(usuarioRepository,"O repositório de usuários não foi informado.");
        this.consultaRepository = Objects.requireNonNull(consultaRepository,"O repositório de consultas não foi informado.");
    }

    public List<Medico> pesquisarMedicos(String nome,Especialidade especialidade) throws IOException {

        Usuario usuario = usuarioService.consultarUsuarioAutenticado();

        if (!(usuario instanceof Paciente paciente)) {
            throw new IllegalStateException("Somente pacientes podem realizar a pesquisa de médicos.");
        }

        List<Medico> medicos = usuarioRepository.listarTodosMedicos();

        return filtrarMedicos(medicos,nome,especialidade,paciente.getPlanoSaude());
    }

    private List<Medico> filtrarMedicos(List<Medico> medicos,String nome,Especialidade especialidade,PlanoSaude planoSaude) {
        String nomePesquisa = nome == null ? "" : nome.trim().toLowerCase(Locale.ROOT);
        List<Medico> medicosFiltrados = new ArrayList<>();
        for (Medico medico : medicos) {
            if (!medico.aceitaPlano(planoSaude)) {
                continue;
            }

            if (!nomePesquisa.isEmpty() && !medico.getNomeUsuario().toLowerCase(Locale.ROOT).contains(nomePesquisa)) {
                continue;
            }

            if (especialidade != null && !medico.getEspecialidade().getClass().equals(especialidade.getClass())) {
                continue;
            }

            medicosFiltrados.add(medico);
        }

        return List.copyOf(medicosFiltrados);
    }

    public Medico identificarMedicoMaisBemAvaliado() throws IOException {

        Usuario usuario = usuarioService.consultarUsuarioAutenticado();

        if (!(usuario instanceof Paciente paciente)) {
            throw new IllegalStateException("Somente pacientes podem consultar o médico mais bem avaliado.");
        }

        List<Medico> medicos = usuarioRepository.listarTodosMedicos();

        List<Medico> medicosElegiveis = filtrarMedicos(medicos, null, null, paciente.getPlanoSaude());

        List<Consulta> consultas = consultaRepository.listarTodas();

        Medico melhorMedico = null;
        double maiorMedia = -1.0;

        for (Medico medico : medicosElegiveis) {

            reconstruirAvaliacoesRecebidas(medico, consultas);

            if (medico.quantidadeDeAvaliacoes() == 0) {
                continue;
            }

            double media = medico.calcularMediaAvaliacoes();

            if (media > maiorMedia) {
                maiorMedia = media;
                melhorMedico = medico;
            }
        }

        return melhorMedico;
    }

    private void reconstruirAvaliacoesRecebidas(Medico medico, List<Consulta> consultas) {

        for (Consulta consulta : consultas) {

            if (!consulta.getMedico().getCPF().equals(medico.getCPF())) {
                continue;
            }

            Avaliacao avaliacaoOriginal = consulta.getAvaliacao();

            if (avaliacaoOriginal == null) {
                continue;
            }

            Consulta consultaReconstruida = new Consulta(
                    medico,
                    consulta.getPaciente(),
                    consulta.getData(),
                    consulta.getValorCobrado(),
                    consulta.getEstado(),
                    consulta.getSintomas(),
                    consulta.getDiagnostico(),
                    consulta.getTratamento(),
                    consulta.getMedicamentos(),
                    consulta.getExames(),
                    consulta.getObservacoes(),
                    true
            );

            Avaliacao avaliacaoReconstruida = new Avaliacao(
                    consultaReconstruida,
                    avaliacaoOriginal.getTexto(),
                    avaliacaoOriginal.getNota()
            );

            medico.adicionarAvaliacao(avaliacaoReconstruida);
        }
    }

    public List<Especialidade> identificarEspecialidadesMaisProcuradas() {
        List<Consulta> consultas = consultaRepository.listarTodas();

        Map<Class<?>, Especialidade> especialidades = new LinkedHashMap<>();
        Map<Class<?>, Integer> quantidades = new LinkedHashMap<>();

        for (Consulta consulta : consultas) {
            if (consulta.getEstado() != EstadoConsulta.REALIZADA) {
                continue;
            }

            Especialidade especialidade = consulta.getMedico().getEspecialidade();
            Class<?> tipoEspecialidade = especialidade.getClass();

            especialidades.putIfAbsent(tipoEspecialidade, especialidade);
            quantidades.merge(tipoEspecialidade, 1, Integer::sum);
        }

        int maiorQuantidade = quantidades.values().stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);

        if (maiorQuantidade == 0) {
            return List.of();
        }

        List<Especialidade> maisProcuradas = new ArrayList<>();

        for (Map.Entry<Class<?>, Integer> entrada : quantidades.entrySet()) {
            if (entrada.getValue() == maiorQuantidade) {
                maisProcuradas.add(especialidades.get(entrada.getKey()));
            }
        }

        return List.copyOf(maisProcuradas);
    }

    public int calcularTotalConsultasRealizadas() {
        List<Consulta> consultas = consultaRepository.listarTodas();

        int total = 0;

        for (Consulta consulta : consultas) {
            if (consulta.getEstado() == EstadoConsulta.REALIZADA) {
                total++;
            }
        }

        return total;
    }

    public double calcularMediaGeralAvaliacoes() {
        List<Consulta> consultas = consultaRepository.listarTodas();

        long somaNotas = 0;
        int totalAvaliacoes = 0;

        for (Consulta consulta : consultas) {
            Avaliacao avaliacao = consulta.getAvaliacao();

            if (avaliacao == null) {
                continue;
            }

            somaNotas += avaliacao.getNota();
            totalAvaliacoes++;
        }

        if (totalAvaliacoes == 0) {
            return 0.0;
        }

        return (double) somaNotas / totalAvaliacoes;
    }

    public Map<Medico, Double> calcularMediasAvaliacoesPorMedico() throws IOException {
        List<Medico> medicos = usuarioRepository.listarTodosMedicos();
        List<Consulta> consultas = consultaRepository.listarTodas();

        Map<Medico, Double> mediasPorMedico = new LinkedHashMap<>();

        for (Medico medico : medicos) {
            reconstruirAvaliacoesRecebidas(medico, consultas);

            if (medico.quantidadeDeAvaliacoes() == 0) {
                continue;
            }

            mediasPorMedico.put(medico, medico.calcularMediaAvaliacoes());
        }

        return Map.copyOf(mediasPorMedico);
    }

    public Map<Medico, Integer> calcularConsultasRealizadasPorMedico()throws IOException {

        List<Medico> medicos = usuarioRepository.listarTodosMedicos();
        List<Consulta> consultas = consultaRepository.listarTodas();

        Map<Medico, Integer> consultasPorMedico = new LinkedHashMap<>();

        for (Medico medico : medicos) {
            consultasPorMedico.put(medico, 0);
        }

        for (Consulta consulta : consultas) {

            if (consulta.getEstado() != EstadoConsulta.REALIZADA) {
                continue;
            }

            String cpfMedicoConsulta = consulta.getMedico().getCPF();

            for (Medico medico : medicos) {

                if (medico.getCPF().equals(cpfMedicoConsulta)) {
                    consultasPorMedico.put(medico,consultasPorMedico.get(medico) + 1);
                    break;
                }
            }
        }

        return Collections.unmodifiableMap(consultasPorMedico);
    }
}
