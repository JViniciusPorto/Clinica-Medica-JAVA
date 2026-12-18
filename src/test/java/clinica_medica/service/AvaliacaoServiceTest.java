package clinica_medica.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.Avaliacao;
import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.CardioLogia;
import clinica_medica.model.especialidade.Especialidade;
import clinica_medica.repository.ConsultaRepository;
import clinica_medica.repository.UsuarioRepository;

public class AvaliacaoServiceTest {
    @TempDir
    Path caminhoTemporario;

    private UsuarioRepository repositorioUsuario;
    private UsuarioService usuarioService;
    private ConsultaRepository consultaRepository;
    private AvaliacaoService avaliacaoService;

    @BeforeEach
    void inicializarAtributos(){
        repositorioUsuario = new UsuarioRepository(caminhoTemporario);
        usuarioService = new UsuarioService(repositorioUsuario);
        consultaRepository = new ConsultaRepository(caminhoTemporario, repositorioUsuario);
    }

    private static Paciente criarObjetoPaciente(){
        return new Paciente("Arthur", "arthur@gmail.com", "123Abcd!", "48551799061", "85989860278", Genero.MASCULINO, LocalDate.of(2007,07,16), PlanoSaude.HAPVIDA);
    }

    private static Paciente criarOutroObjetoPaciente(){
        return new Paciente("Arthur", "arthurAlmeida@gmail.com", "123Abcd!", "57554529030", "83973622585", Genero.MASCULINO, LocalDate.of(2007,07,16), PlanoSaude.HAPVIDA);
    }

    private static Medico criarObjetoMedico(){
        Especialidade especialidade = new CardioLogia();
        BigDecimal valorBase = new BigDecimal("100.0");
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.HAPVIDA);
        planos.add(PlanoSaude.BRADESCO);
        return new Medico("Arthur", "arthur123@gmail.com", "123Abcd!", "39557864044", "85989860278", Genero.MASCULINO, especialidade, planos, valorBase);
    }

    private static Medico criarOutroObjetoMedico(){
        Especialidade especialidade = new CardioLogia();
        BigDecimal valorBase = new BigDecimal("100.0");
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.HAPVIDA);
        planos.add(PlanoSaude.BRADESCO);
        return new Medico("Arthur", "arthurSilva@gmail.com", "123Abcd!", "19083189023", "82979767483", Genero.MASCULINO, especialidade, planos, valorBase);
    }

    private void simularRealizacaoConsulta(Medico medico, Paciente paciente){
        Consulta consulta = new Consulta(medico, paciente, LocalDate.now(), medico.calcularValorConsulta());
        consulta.realizarConsulta("Tosse", "Gripe", "Nenhum", "Benegrip", "Nenhum", "Nenhum");
        consultaRepository.salvar(consulta);
    }

    @Test
    void deveLancarExcecaoQuandoUsuarioServiceForNull(){
        assertThrows(
            NullPointerException.class, 
            () -> new AvaliacaoService(null, consultaRepository)
        );
    }

    @Test
    void deveLancarExcecaoQuandoConsultaRepositoryForNull(){
        assertThrows(
            NullPointerException.class, 
            () -> new AvaliacaoService(usuarioService, null)
        );
    }

    @Test
    void deveRegistrarCorretamenteAvaliacao() throws IOException{
        Paciente paciente = criarObjetoPaciente();
        String email = paciente.getEmail();
        String cpfPaciente = paciente.getCPF();
        String senha = paciente.getSenha();
        usuarioService.cadastrarUsuario(paciente);

        Medico medicoAntes = criarObjetoMedico();
        String cpf = medicoAntes.getCPF();
        usuarioService.cadastrarUsuario(medicoAntes);

        usuarioService.autenticarUsuario(email, senha);
        simularRealizacaoConsulta(medicoAntes, paciente);

        avaliacaoService = new AvaliacaoService(usuarioService, consultaRepository);
        String texto = "Muito Bom!";
        int nota = 4;

        assertDoesNotThrow(
            () -> avaliacaoService.registrarAvaliacao(cpf, LocalDate.now(), texto, nota)
        );
        Consulta consulta = consultaRepository.buscar(cpf, cpfPaciente, LocalDate.now());
        assertEquals(cpf, consulta.getMedico().getCPF());
        assertEquals(cpfPaciente, consulta.getPaciente().getCPF());
        assertEquals(LocalDate.now(), consulta.getData());
        assertEquals(texto, consulta.getAvaliacao().getTexto());
        assertEquals(nota, consulta.getAvaliacao().getNota());
        Medico medico = consulta.getMedico();
        Avaliacao avaliacao = medico.getAvaliacoesRecebidas().getFirst();
        assertEquals(texto, avaliacao.getTexto());
        assertEquals(nota, avaliacao.getNota());
    }

    @Test
    void deveLancarExcecaoQuandoUsuarioForMedico() throws IOException{
        Medico medico = criarObjetoMedico();
        String cpfMedico = medico.getCPF();
        String email = medico.getEmail();
        String senha = medico.getSenha();
        usuarioService.cadastrarUsuario(medico);
        usuarioService.autenticarUsuario(email, senha);

        Paciente paciente = criarObjetoPaciente();
        usuarioService.cadastrarUsuario(paciente);

        simularRealizacaoConsulta(medico, paciente);

        String texto = "Muito bom!";
        int nota = 4;
        avaliacaoService = new AvaliacaoService(usuarioService, consultaRepository);

        IllegalStateException excecao = assertThrows(
            IllegalStateException.class, 
            () -> avaliacaoService.registrarAvaliacao(cpfMedico, LocalDate.now(), texto, nota)
        );

        assertEquals("Somente pacientes podem registrar avaliações.", excecao.getMessage());
    }

    @Test
    void deveLancarExcecaoQuandoConsultaNaoEncontradaParaOCPFInformado() throws IOException{
        Paciente paciente = criarObjetoPaciente();
        String email = paciente.getEmail();
        String senha = paciente.getSenha();
        usuarioService.cadastrarUsuario(paciente);
        usuarioService.autenticarUsuario(email, senha);
        Medico medico = criarObjetoMedico();
        usuarioService.cadastrarUsuario(medico);
        simularRealizacaoConsulta(medico, paciente);
        avaliacaoService = new AvaliacaoService(usuarioService, consultaRepository);
        String cpfNaoRegistrado = "31409476073";
        String texto = "Muito Bom";
        int nota = 4;
        DadosInvalidosException excecao = assertThrows(
            DadosInvalidosException.class, 
            () -> avaliacaoService.registrarAvaliacao(cpfNaoRegistrado, LocalDate.now(), texto, nota)
        );
        assertEquals("Não foi encontrada uma consulta para os dados informados.",excecao.getMessage());
    }

    @Test
    void deveLancarExcecaoQuandoTentarAvaliarAMesmaConsultaDuasVezes() throws IOException{
        Paciente paciente = criarObjetoPaciente();
        String email = paciente.getEmail();
        String senha = paciente.getSenha();
        usuarioService.cadastrarUsuario(paciente);
        usuarioService.autenticarUsuario(email, senha);
        Medico medico = criarObjetoMedico();
        String cpf = medico.getCPF();
        usuarioService.cadastrarUsuario(medico);
        simularRealizacaoConsulta(medico, paciente);
        avaliacaoService = new AvaliacaoService(usuarioService, consultaRepository);
        String texto = "Muito Bom";
        int nota = 4;
        avaliacaoService.registrarAvaliacao(cpf, LocalDate.now(), texto, nota);
        String textoNovo = "Muito Ruim";
        int notaNova = 1;
        DadosInvalidosException excecao = assertThrows(
            DadosInvalidosException.class, 
            () -> avaliacaoService.registrarAvaliacao(cpf, LocalDate.now(), textoNovo, notaNova)
        );

        assertEquals("Esta consulta já possui uma avaliação.",excecao.getMessage());
    }

    private void preencherConsultasComAvaliacoes(Medico medico, Paciente paciente, String texto, int nota, String senha) throws IOException {
        String email = paciente.getEmail();

        simularRealizacaoConsulta(medico, paciente);

        usuarioService.autenticarUsuario(email, senha);

        avaliacaoService.registrarAvaliacao(medico.getCPF(), LocalDate.now(), texto, nota);

        usuarioService.encerrarSessao();

    }

    @Test
    void deveRetornarListaDeAvaliacoesDoMedicoQuandoCPFForInformado() throws IOException{
        Paciente paciente1 = criarObjetoPaciente();
        String senha1 = paciente1.getSenha();
        usuarioService.cadastrarUsuario(paciente1);

        Paciente paciente2 = criarOutroObjetoPaciente();
        String senha2 = paciente2.getSenha();
        usuarioService.cadastrarUsuario(paciente2);

        Medico medico1 = criarObjetoMedico();
        Medico medico2 = criarOutroObjetoMedico();
        avaliacaoService = new AvaliacaoService(usuarioService, consultaRepository);
        //Avaliando médico 1
        String textoP1M1 = "Bom Atendimento";
        int notaP1M1 = 4;
        preencherConsultasComAvaliacoes(medico1, paciente1, textoP1M1, notaP1M1,senha1);

        String textoP2M1 = "Excelente Atendimento";
        int notaP2M1 = 5;
        preencherConsultasComAvaliacoes(medico1, paciente2, textoP2M1, notaP2M1,senha2);

         //Avaliando médico 2
        String textoP1M2 = "Atendimento Ok";
        int notaP1M2 = 3;
        preencherConsultasComAvaliacoes(medico2, paciente1, textoP1M2, notaP1M2,senha1);

        String textoP2M2 = "Excelente Atendimento";
        int notaP2M2 = 5;
        preencherConsultasComAvaliacoes(medico2, paciente2, textoP2M2, notaP2M2,senha2);
        
        List<Avaliacao> avaliacoesMedico1 = avaliacaoService.consultarAvaliacoesPorMedico(medico1.getCPF());
        
        //Verificando se as informações foram mantidas para o médico 1
        assertEquals(2, avaliacoesMedico1.size());
        assertEquals(textoP1M1, avaliacoesMedico1.get(0).getTexto());
        assertEquals(notaP1M1, avaliacoesMedico1.get(0).getNota());
        assertEquals(textoP2M1, avaliacoesMedico1.get(1).getTexto());
        assertEquals(notaP2M1, avaliacoesMedico1.get(1).getNota());

        List<Avaliacao> avaliacoesMedico2 = avaliacaoService.consultarAvaliacoesPorMedico(medico2.getCPF());
        
        //Verificando se as informações foram mantidas para o médico 2
        assertEquals(2, avaliacoesMedico2.size());
        assertEquals(textoP1M2, avaliacoesMedico2.get(0).getTexto());
        assertEquals(notaP1M2, avaliacoesMedico2.get(0).getNota());
        assertEquals(textoP2M2, avaliacoesMedico2.get(1).getTexto());
        assertEquals(notaP2M2, avaliacoesMedico2.get(1).getNota());
    }
}
