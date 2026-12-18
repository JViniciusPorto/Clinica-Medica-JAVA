package clinica_medica.ui.core;

import java.nio.file.Path;
import java.time.LocalDate;

import clinica_medica.repository.ConsultaRepository;
import clinica_medica.repository.ContaRepositorioArquivo;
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

/**
 * Inicializa o sistema na ordem indicada no planejamento do grupo:
 * <ol>
 *   <li>usuários (médicos e pacientes);</li>
 *   <li>consultas, já ligadas aos médicos/pacientes carregados (prontuários e avaliações
 *       são reconstruídos a partir das consultas realizadas);</li>
 *   <li>contas, ligadas às consultas;</li>
 *   <li>listas de espera, pelos CPFs, na ordem original;</li>
 *   <li>notificações, ligadas aos pacientes destinatários.</li>
 * </ol>
 * Em seguida são criados os services, dos que dependem só de repositórios para os que dependem de outros services.
 */
public final class InicializadorSistema {
    private InicializadorSistema() {}

    /** Pasta de dados: "data" por padrão, ou o valor de -Dclinica.dados=caminho. */
    public static Path diretorioDeDados() {
        return Path.of(System.getProperty("clinica.dados", "data"));
    }

    public static ContextoSistema criar() {
        return criar(diretorioDeDados());
    }

    public static ContextoSistema criar(Path base) {
        // 1) usuários
        UsuarioRepository usuarios = new UsuarioRepository(base);

        // 2) consultas (reconstroem consultas, prontuários e avaliações com os usuários carregados)
        ConsultaRepository consultas = new ConsultaRepository(base, usuarios);

        // 3) contas (cada conta recupera a sua consulta)
        ContaRepositorioArquivo contas = new ContaRepositorioArquivo(base, consultas);

        // 4) listas de espera
        ListaEsperaRepository listas = new ListaEsperaRepository(base, usuarios);

        // 5) notificações
        NotificacaoRepository repositorioNotificacoes = new NotificacaoRepository(base, usuarios);

        // services
        UsuarioService usuarioService = new UsuarioService(usuarios);
        NotificacaoService notificacaoService = new NotificacaoService(repositorioNotificacoes);
        ContaService contaService = new ContaService(contas);
        ConsultaService consultaService = new ConsultaService(consultas, listas, notificacaoService, contaService);
        // Encerra consultas agendadas e filas de espera cuja data já passou
        consultaService.encerrarPendenciasVencidas(LocalDate.now());

        AvaliacaoService avaliacaoService = new AvaliacaoService(usuarioService, consultas);
        ProntuarioService prontuarioService = new ProntuarioService(consultas);
        EstatisticasService estatisticasService = new EstatisticasService(usuarioService, usuarios, consultas);

        return new ContextoSistema(usuarios, consultas, contas, listas, repositorioNotificacoes,
                usuarioService, notificacaoService, contaService, consultaService,
                avaliacaoService, prontuarioService, estatisticasService);
    }
}
