package clinica_medica.ui.core;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import clinica_medica.exceptions.PersistenciaException;
import clinica_medica.model.Avaliacao;
import clinica_medica.model.Consulta;
import clinica_medica.model.ListaEspera;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.Usuario;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.Especialidade;
import clinica_medica.repository.ConsultaRepository;
import clinica_medica.repository.ContaRepositorio;
import clinica_medica.repository.ListaEsperaRepository;
import clinica_medica.repository.NotificacaoRepository;
import clinica_medica.repository.UsuarioRepository;
import clinica_medica.service.AvaliacaoService;
import clinica_medica.service.ConsultaService;
import clinica_medica.service.ContaService;
import clinica_medica.service.EstatisticasService;
import clinica_medica.service.NotificacaoService;
import clinica_medica.service.ProntuarioService;
import clinica_medica.service.UsuarioService;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Formatos;

/**
 * Agrupa repositórios e services já inicializados (ver {@link InicializadorSistema}) e oferece
 * consultas de leitura prontas para as telas. Nenhuma regra de negócio é implementada aqui:
 * tudo o que altera dados passa pelos services existentes.
 */
public final class ContextoSistema {
    public final UsuarioRepository usuarioRepositorio;
    public final ConsultaRepository consultaRepositorio;
    public final ContaRepositorio contaRepositorio;
    public final ListaEsperaRepository listaEsperaRepositorio;
    public final NotificacaoRepository notificacaoRepositorio;

    public final UsuarioService usuarioService;
    public final NotificacaoService notificacaoService;
    public final ContaService contaService;
    public final ConsultaService consultaService;
    public final AvaliacaoService avaliacaoService;
    public final ProntuarioService prontuarioService;
    public final EstatisticasService estatisticasService;

    ContextoSistema(UsuarioRepository usuarioRepositorio, ConsultaRepository consultaRepositorio,
                    ContaRepositorio contaRepositorio, ListaEsperaRepository listaEsperaRepositorio,
                    NotificacaoRepository notificacaoRepositorio, UsuarioService usuarioService,
                    NotificacaoService notificacaoService, ContaService contaService,
                    ConsultaService consultaService, AvaliacaoService avaliacaoService,
                    ProntuarioService prontuarioService, EstatisticasService estatisticasService) {
        this.usuarioRepositorio = usuarioRepositorio;
        this.consultaRepositorio = consultaRepositorio;
        this.contaRepositorio = contaRepositorio;
        this.listaEsperaRepositorio = listaEsperaRepositorio;
        this.notificacaoRepositorio = notificacaoRepositorio;
        this.usuarioService = usuarioService;
        this.notificacaoService = notificacaoService;
        this.contaService = contaService;
        this.consultaService = consultaService;
        this.avaliacaoService = avaliacaoService;
        this.prontuarioService = prontuarioService;
        this.estatisticasService = estatisticasService;
    }

    // ---------- sessão ----------

    public Usuario usuarioAutenticado() {
        return usuarioService.consultarUsuarioAutenticado();
    }

    public boolean autenticadoComoMedico() {
        return usuarioAutenticado() instanceof Medico;
    }

    public Paciente pacienteAutenticado() {
        if (usuarioAutenticado() instanceof Paciente paciente) return paciente;
        throw new IllegalStateException("Esta área é exclusiva de pacientes.");
    }

    public Medico medicoAutenticado() {
        if (usuarioAutenticado() instanceof Medico medico) return medico;
        throw new IllegalStateException("Esta área é exclusiva de médicos.");
    }

    // ---------- usuários ----------

    public List<Medico> todosMedicos() {
        try {
            return usuarioRepositorio.listarTodosMedicos();
        } catch (IOException e) {
            throw new PersistenciaException("Não foi possível carregar os médicos: " + e.getMessage());
        }
    }

    /** Médicos que o paciente autenticado pode ver (filtro de plano feito pelo EstatisticasService). */
    public List<Medico> medicosVisiveis(String nome, Especialidade especialidade) {
        try {
            return estatisticasService.pesquisarMedicos(nome, especialidade);
        } catch (IOException e) {
            throw new PersistenciaException("Não foi possível pesquisar os médicos: " + e.getMessage());
        }
    }

    public Medico buscarMedico(String cpf) {
        try {
            return usuarioRepositorio.buscarPorCPF(cpf) instanceof Medico medico ? medico : null;
        } catch (IOException e) {
            throw new PersistenciaException("Não foi possível carregar o médico: " + e.getMessage());
        }
    }

    // ---------- apresentação de médicos ----------

    public ResumoMedico resumo(Medico medico) {
        List<Avaliacao> avaliacoes = avaliacaoService.consultarAvaliacoesPorMedico(medico.getCPF());
        double media = avaliacoes.stream().mapToInt(Avaliacao::getNota).average().orElse(0.0);
        int realizadas = (int) consultaRepositorio.listarPorMedico(medico.getCPF()).stream()
                .filter(c -> c.getEstado() == EstadoConsulta.REALIZADA).count();
        return new ResumoMedico(medico, media, avaliacoes.size(), realizadas, avaliacoes);
    }

    // ---------- consultas e filas ----------

    public List<Consulta> consultasDoPaciente(Paciente paciente) {
        return consultaRepositorio.listarPorPaciente(paciente.getCPF());
    }

    public List<Consulta> consultasDoMedico(Medico medico) {
        return consultaRepositorio.listarPorMedico(medico.getCPF());
    }

    public List<Consulta> agendadasNoDia(Medico medico, LocalDate data) {
        return consultasDoMedico(medico).stream()
                .filter(c -> c.getData().equals(data) && c.getEstado() == EstadoConsulta.AGENDADA).toList();
    }

    public ListaEspera filaDe(Medico medico, LocalDate data) {
        return listaEsperaRepositorio.buscar(medico.getCPF(), data);
    }

    public int tamanhoDaFila(Medico medico, LocalDate data) {
        ListaEspera fila = filaDe(medico, data);
        return fila == null ? 0 : fila.tamanho();
    }

    public List<ListaEspera> filasDoPaciente(Paciente paciente) {
        return listaEsperaRepositorio.listarTodas().stream()
                .filter(f -> f.contemPaciente(paciente))
                .sorted(Comparator.comparing(ListaEspera::getData)).toList();
    }

    public int totalNasFilas(Medico medico) {
        return listaEsperaRepositorio.listarTodas().stream()
                .filter(f -> f.getMedico().getCPF().equals(medico.getCPF()))
                .mapToInt(ListaEspera::tamanho).sum();
    }

    /**
     * Valor que o paciente efetivamente deve pagar: pacientes com plano não pagam pela consulta
     * (regra do enunciado); sem plano, vale o valor cobrado na consulta.
     */
    public BigDecimal valorDevido(Paciente paciente, Consulta consulta) {
        return planoDoAtendimento(paciente, consulta) == PlanoSaude.NAO_TENHO ? consulta.getValorCobrado() : BigDecimal.ZERO;
    }

    /**
     * Plano que vale para a consulta: o registrado no atendimento (consultas realizadas) ou,
     * enquanto ela não foi realizada, o plano atual do paciente.
     */
    public PlanoSaude planoDoAtendimento(Paciente paciente, Consulta consulta) {
        return consulta.getPlanoSaudeAtendimento() != null ? consulta.getPlanoSaudeAtendimento() : paciente.getPlanoSaude();
    }

    // ---------- estatísticas ----------

    public PainelEstatisticas carregarEstatisticas() {
        try {
            Map<Medico, Integer> porMedico = estatisticasService.calcularConsultasRealizadasPorMedico();
            Map<Medico, Double> medias = estatisticasService.calcularMediasAvaliacoesPorMedico();

            List<PainelEstatisticas.Item> consultas = new ArrayList<>();
            porMedico.forEach((m, q) -> consultas.add(
                    new PainelEstatisticas.Item(Formatos.tituloMedico(m), q, String.valueOf(q))));
            consultas.sort(Comparator.comparingDouble(PainelEstatisticas.Item::valor).reversed());

            List<PainelEstatisticas.Item> mediasItens = new ArrayList<>();
            medias.forEach((m, v) -> mediasItens.add(
                    new PainelEstatisticas.Item(Formatos.tituloMedico(m), v, Formatos.nota(v))));
            mediasItens.sort(Comparator.comparingDouble(PainelEstatisticas.Item::valor).reversed());

            Medico melhor = medias.entrySet().stream()
                    .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
            ResumoMedico resumoMelhor = melhor == null ? null : resumo(melhor);

            // especialidade mais procurada: o service informa quais são; contamos as consultas só para exibir
            List<Especialidade> maisProcuradas = estatisticasService.identificarEspecialidadesMaisProcuradas();
            String nomeEspecialidade = null;
            int quantidade = 0;
            if (!maisProcuradas.isEmpty()) {
                List<String> nomes = new ArrayList<>();
                for (Especialidade e : maisProcuradas) nomes.add(Catalogo.rotulo(e));
                nomeEspecialidade = String.join(" / ", nomes);
                Map<Class<?>, Integer> contagem = new LinkedHashMap<>();
                porMedico.forEach((m, q) -> contagem.merge(m.getEspecialidade().getClass(), q, Integer::sum));
                quantidade = contagem.getOrDefault(maisProcuradas.get(0).getClass(), 0);
            }

            return new PainelEstatisticas(resumoMelhor, nomeEspecialidade, quantidade,
                    estatisticasService.calcularTotalConsultasRealizadas(),
                    estatisticasService.calcularMediaGeralAvaliacoes(), consultas, mediasItens);
        } catch (IOException e) {
            throw new PersistenciaException("Não foi possível calcular as estatísticas: " + e.getMessage());
        }
    }
}
