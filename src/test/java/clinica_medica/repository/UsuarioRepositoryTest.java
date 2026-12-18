package clinica_medica.repository;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mindrot.jbcrypt.BCrypt;

import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.Usuario;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.CardioLogia;
import clinica_medica.model.especialidade.Especialidade;

public class UsuarioRepositoryTest {
    @TempDir 
    Path caminhoTemporario;

    private UsuarioRepository repositorio;

    @BeforeEach 
    void inicializarUsuarioRepositorio(){
        repositorio = new UsuarioRepository(caminhoTemporario);
    }

    private Paciente criarObjetoPaciente(){
        return new Paciente("Arthur", "arthur@gmail.com", "123Abcd!", "48551799061", "85989860278", Genero.MASCULINO, LocalDate.of(2007,07,16), PlanoSaude.HAPVIDA);
    }

    @Test 
    void deveCriarDiretorioEArquivoAoCadastrarPaciente(){
        Paciente paciente = criarObjetoPaciente();
        try {
            repositorio.salvarDadosGeraisUsuario(paciente);
        } catch (Exception e) {
            e.printStackTrace();
        }
        Path caminhoPaciente = caminhoTemporario.resolve("pacientes").resolve(paciente.getCPF());
        Path arquivoPaciente = caminhoPaciente.resolve("dados.txt");
        assertTrue(Files.exists(caminhoPaciente), "Deveria ter criado o diretório do paciente");
        assertTrue(Files.isDirectory(caminhoPaciente), "O caminho deveria ser um diretório");
        assertTrue(Files.exists(arquivoPaciente), "Deveria ter criado o arquivo de dados gerais do paciente");
        assertTrue(Files.isRegularFile(arquivoPaciente), "O caminho deveria representar um arquivo");
    }

    private Medico criarObjetoMedico(){
        Especialidade especialidade = new CardioLogia();
        BigDecimal valorBase = new BigDecimal("100.0");
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.HAPVIDA);
        planos.add(PlanoSaude.BRADESCO);
        return new Medico("Arthur", "arthur123@gmail.com", "123Abcd!", "39557864044", "85989860278", Genero.MASCULINO, especialidade, planos, valorBase);
    }

    @Test 
    void deveCriarDiretorioEArquivoAoCadastrarMedico(){
        Medico medico = criarObjetoMedico();
        try {
            repositorio.salvarDadosGeraisUsuario(medico);
        } catch (Exception e) {
            e.printStackTrace();
        }
        Path caminhoMedico = caminhoTemporario.resolve("medicos").resolve(medico.getCPF());
        Path arquivoMedico = caminhoMedico.resolve("dados.txt");
        assertTrue(Files.exists(caminhoMedico), "Deveria ter criado o diretório do médico");
        assertTrue(Files.isDirectory(caminhoMedico), "O caminho deveria ser um diretório");
        assertTrue(Files.exists(arquivoMedico), "Deveria ter criado o arquivo de dados gerais do médico");
        assertTrue(Files.isRegularFile(arquivoMedico), "O caminho deveria representar um arquivo");
    }

    @Test 
    void deveRegistrarCorretamenteOIndiceAoCadastrarUmPaciente() throws IOException{
        Paciente paciente = criarObjetoPaciente();
        String senha = paciente.getSenha();
        repositorio.salvarDadosGeraisUsuario(paciente);
        Path arquivoIndice = caminhoTemporario.resolve("indice_usuarios.txt");
        assertTrue(Files.exists(arquivoIndice), "Deveria ter criado um arquivo de índices");
        List<String> linhas = Files.readAllLines(arquivoIndice);
        assertEquals(1, linhas.size(),"O índice deveria possuir exatamente um registro.");
        String[] campos = linhas.get(0).split(";",-1);
        assertEquals(4, campos.length,"O registro deveria possuir quatro campos.");
        assertEquals("arthur@gmail.com", campos[0],"O e-mail registrado deveria corresponder ao paciente.");
        assertTrue(BCrypt.checkpw(senha, campos[1]),"O hash registrado deveria corresponder à senha original.");
        assertEquals(paciente.getCPF(), campos[2],"O CPF registrado deveria corresponder ao paciente.");
        assertEquals("paciente", campos[3],"O tipo registrado deveria ser paciente.");
    }

    @Test 
    void deveMudarSenhaParaHashCorretamenteAoCadastrarUsuario() throws IOException{
        Paciente paciente = criarObjetoPaciente();
        String senha = paciente.getSenha();
        String senhaHash = paciente.getSenhaHash();
        assertNull(senhaHash);
        repositorio.salvarDadosGeraisUsuario(paciente);
        assertNull(paciente.getSenha());
        senhaHash = paciente.getSenhaHash();
        assertNotNull(senhaHash);
        assertTrue(BCrypt.checkpw(senha, senhaHash),"O hash registrado deveria corresponder à senha original.");
    }

    @Test 
    void deveImpedirCadastroDeUsuarioComEmailIgual() throws IOException{
        Paciente pacienteRegistrado = criarObjetoPaciente();
        Paciente pacientePosterior = new Paciente("Arthur", "arthur@gmail.com", "123Abcd!", "99670793041", "85989860278", Genero.MASCULINO, LocalDate.of(2007, 7, 16), PlanoSaude.HAPVIDA);
        repositorio.salvarDadosGeraisUsuario(pacienteRegistrado);
        IllegalArgumentException excecao = assertThrows(
            IllegalArgumentException.class, 
            () -> repositorio.salvarDadosGeraisUsuario(pacientePosterior)
        );
        assertEquals("Já existe um usuário cadastrado com esse e-mail.", excecao.getMessage());
    }

    @Test
    void deveImpedirCadastroUsuarioComEmailDirerenteApenasPelasMaiusculas() throws IOException{
        Paciente pacienteRegistrado = criarObjetoPaciente();
        Paciente pacientePosterior = new Paciente("Arthur", "Arthur@gmail.com", "123Abcd!", "99670793041", "85989860278", Genero.MASCULINO, LocalDate.of(2007, 7, 16), PlanoSaude.HAPVIDA);
        repositorio.salvarDadosGeraisUsuario(pacienteRegistrado);
        IllegalArgumentException excecao = assertThrows(
            IllegalArgumentException.class, 
            () -> repositorio.salvarDadosGeraisUsuario(pacientePosterior)
        );
        assertEquals("Já existe um usuário cadastrado com esse e-mail.", excecao.getMessage());
    }

    @Test
    void deveImpedirCadastroUsuarioComCPFIgual() throws IOException{
        Paciente pacienteRegistrado = criarObjetoPaciente();
        Paciente pacientePosterior = criarObjetoPaciente();
        pacientePosterior.alterarEmail("arthur123@gmail.com");
        repositorio.salvarDadosGeraisUsuario(pacienteRegistrado);
        IllegalArgumentException excecao = assertThrows(
            IllegalArgumentException.class, 
            () -> repositorio.salvarDadosGeraisUsuario(pacientePosterior)
        );
        assertEquals("Já existe um usuário cadastrado com esse CPF.", excecao.getMessage());
    }

    @Test 
    void deveImpedirCadastroUsuarioNull() throws IOException{
        IllegalArgumentException excecao = assertThrows(
            IllegalArgumentException.class, 
            () -> repositorio.salvarDadosGeraisUsuario(null)
        );
        assertEquals("Usuário não informado.",excecao.getMessage());
    }

    @Test
    void deveExecutarRollbackQuandoFalharRegistroNoIndice() throws IOException {

        Paciente paciente = criarObjetoPaciente();

        // 1. Prepara o arquivo de índice vazio.
        Path arquivoIndice = caminhoTemporario.resolve("indice_usuarios.txt");
        Files.createFile(arquivoIndice);

        byte[] indiceAntes = Files.readAllBytes(arquivoIndice);

        // 2. Cria um diretório vazio no lugar do arquivo temporário do índice.
        Path temporarioIndice = caminhoTemporario.resolve("indice_usuarios.txt.tmp");
        Files.createDirectory(temporarioIndice);

        // 3. Tenta cadastrar o paciente e espera que ocorra uma IOException.
        assertThrows(
            IOException.class,
            () -> repositorio.salvarDadosGeraisUsuario(paciente)
        );

        // 4. Verifica se o índice permaneceu igual.
        byte[] indiceDepois = Files.readAllBytes(arquivoIndice);

        assertArrayEquals(indiceAntes, indiceDepois);

        // 5. Verifica se o arquivo de dados foi removido.
        Path diretorioPaciente = caminhoTemporario.resolve("pacientes").resolve(paciente.getCPF());

        Path arquivoDados = diretorioPaciente.resolve("dados.txt");

        assertFalse(Files.exists(arquivoDados));

        // 6. Verifica se o caminho temporário foi limpo.
        assertFalse(Files.exists(temporarioIndice));
    }

    @Test 
    void deveAutentificarCorretamentePacienteQuandoDadosValidos() throws IOException{
        Paciente pacienteRegistrado = criarObjetoPaciente();
        String email = pacienteRegistrado.getEmail();
        String senha = pacienteRegistrado.getSenha();
        repositorio.salvarDadosGeraisUsuario(pacienteRegistrado);
        Usuario pacienteRecuperado = repositorio.autenticarUsuario(email, senha);
        assertNotNull(pacienteRecuperado);
        assertTrue(pacienteRecuperado instanceof Paciente, "Deveria retornar um usuário inicializado como um paciente");
        assertNull(pacienteRecuperado.getSenha());
        assertEquals(pacienteRegistrado.getNomeUsuario(), pacienteRecuperado.getNomeUsuario());
        assertEquals(pacienteRegistrado.getEmail(), pacienteRecuperado.getEmail());
        assertEquals(pacienteRegistrado.getCPF(), pacienteRecuperado.getCPF());
        assertEquals(pacienteRegistrado.getTelefone(), pacienteRecuperado.getTelefone());
        assertEquals(pacienteRegistrado.getGenero(), pacienteRecuperado.getGenero());
        assertTrue(BCrypt.checkpw(senha, pacienteRecuperado.getSenhaHash()), "O hash registrado deveria corresponder à senha original.");
        Paciente paciente = (Paciente)pacienteRecuperado;
        assertEquals(pacienteRegistrado.getDataNascimento(), paciente.getDataNascimento());
        assertEquals(pacienteRegistrado.getPlanoSaude(), paciente.getPlanoSaude());
    }

    @Test 
    void deveAutentificarCorretamenteMedicoQuandoDadosValidos() throws IOException{
        Medico medicoRegistrado = criarObjetoMedico();
        String email = medicoRegistrado.getEmail();
        String senha = medicoRegistrado.getSenha();
        repositorio.salvarDadosGeraisUsuario(medicoRegistrado);
        Medico medicoRecuperado = (Medico)repositorio.autenticarUsuario(email, senha);
        assertNotNull(medicoRecuperado);
        assertNull(medicoRecuperado.getSenha());
        assertEquals(medicoRegistrado.getNomeUsuario(), medicoRecuperado.getNomeUsuario());
        assertEquals(medicoRegistrado.getEmail(), medicoRecuperado.getEmail());
        assertEquals(medicoRegistrado.getCPF(), medicoRecuperado.getCPF());
        assertEquals(medicoRegistrado.getTelefone(), medicoRecuperado.getTelefone());
        assertTrue(BCrypt.checkpw(senha,medicoRecuperado.getSenhaHash()), "O hash registrado deveria corresponder à senha original.");
        assertEquals(medicoRegistrado.getGenero(), medicoRecuperado.getGenero());
        assertTrue(medicoRecuperado.getPlanosAceitos().containsAll(medicoRegistrado.getPlanosAceitos()) &&
        medicoRegistrado.getPlanosAceitos().containsAll(medicoRecuperado.getPlanosAceitos()), "Os planos aceitos pelo médico dveriam ser os mesmos.");
        assertEquals(medicoRegistrado.getClass().getSimpleName(), medicoRecuperado.getClass().getSimpleName());
        assertEquals(0, medicoRegistrado.getValorBase().compareTo(medicoRecuperado.getValorBase()));
    }

    @Test
    void deveRetornarNullNaAutentificacaoQuandoSenhaInformadaForIncorreta() throws IOException{
        Paciente pacienteRegistrado = criarObjetoPaciente();
        repositorio.salvarDadosGeraisUsuario(pacienteRegistrado);
        String email = pacienteRegistrado.getEmail();
        String senhaIncorreta = "!dcbA321";
        assertNull(repositorio.autenticarUsuario(email,senhaIncorreta));
    }

    @Test 
    void deveRetornarNullNaAutentificacaoQuandoEmailInexistente() throws IOException{
        Paciente pacienteRegistrado = criarObjetoPaciente();
        String emailInexistente = "joao@gmail.com";
        String senha = pacienteRegistrado.getSenha();
        repositorio.salvarDadosGeraisUsuario(pacienteRegistrado);
        assertNull(repositorio.autenticarUsuario(emailInexistente, senha));
    }

    @Test
    void deveAutentificarUsuarioComEmailsDirerentesPorMaiusculas() throws IOException{
        Paciente paciente = criarObjetoPaciente();
        repositorio.salvarDadosGeraisUsuario(paciente);
        Paciente pacienteRecuperado = (Paciente)repositorio.autenticarUsuario("Arthur@gmail.com","123Abcd!");
        assertNotNull(pacienteRecuperado);
    }

    @Test 
    void deveAtualizarDadosDoUsuarioQuandoDadosAlterados() throws IOException{
        Usuario paciente = criarObjetoPaciente();
        String email = paciente.getEmail();
        String senha = paciente.getSenha();
        repositorio.salvarDadosGeraisUsuario(paciente);
        paciente.alterarNomeUsuario("João");
        paciente.alterarTelefone("85989862179");
        repositorio.atualizarDadosGeraisUsuario(paciente);
        Usuario pacienteDepoisDoArquivo = repositorio.autenticarUsuario(email, senha);
        assertEquals("João",paciente.getNomeUsuario());
        assertEquals("85989862179", paciente.getTelefone());
        assertEquals(paciente.getNomeUsuario(), pacienteDepoisDoArquivo.getNomeUsuario());
        assertEquals(paciente.getTelefone(), pacienteDepoisDoArquivo.getTelefone());
    }

    @Test
    void deveAtualizarDadosDoPacienteQuandoDadosAlterados() throws IOException{
        Paciente paciente = criarObjetoPaciente();
        String email = paciente.getEmail();
        String senha = paciente.getSenha();
        repositorio.salvarDadosGeraisUsuario(paciente);
        paciente.alterarPlanoSaude(PlanoSaude.SULAMERICA);
        repositorio.atualizarDadosGeraisUsuario(paciente);
        Paciente pacienteDepoisDoarquivo = (Paciente)repositorio.autenticarUsuario(email, senha);
        assertEquals(paciente.getPlanoSaude(), pacienteDepoisDoarquivo.getPlanoSaude());
    }

    @Test 
    void deveAtualizarDadosDoMedicoQuandoDadosAlterados() throws IOException{
        Medico medico = criarObjetoMedico();
        String email = medico.getEmail();
        String senha = medico.getSenha();
        repositorio.salvarDadosGeraisUsuario(medico);
        medico.adicionarPlanoAceito(PlanoSaude.SULAMERICA);
        repositorio.atualizarDadosGeraisUsuario(medico);
        Medico medicoDepoisDoArquivo = (Medico)repositorio.autenticarUsuario(email, senha);
        assertTrue(medico.getPlanosAceitos().containsAll(medicoDepoisDoArquivo.getPlanosAceitos()) &&
        medicoDepoisDoArquivo.getPlanosAceitos().containsAll(medico.getPlanosAceitos()), "Deveria ter atualizado os planos aceitos pelo médico.");
    }

    @Test 
    void deveAtualizarDadosEIndiceQuandoEmailForAlterado() throws IOException{
        Paciente paciente = criarObjetoPaciente();
        String senha = paciente.getSenha();
        repositorio.salvarDadosGeraisUsuario(paciente);
        paciente.alterarEmail("arthur123@gmail.com");
        String email = paciente.getEmail();
        repositorio.atualizarDadosGeraisUsuario(paciente);
        Paciente pacienteDepoisDoArquivo = (Paciente)repositorio.autenticarUsuario(email, senha);
        assertEquals(paciente.getEmail(), pacienteDepoisDoArquivo.getEmail());
    }

    @Test 
    void deveImpedirAtualizacaoDeEmailQuandoHaOutroUsuarioCadastradoComEle() throws IOException{
        Paciente paciente1 = new Paciente("Arthur", "arthur123@gmail.com", "123Abcd!", "99670793041", "85989860278", Genero.MASCULINO, LocalDate.of(2007, 7, 16), PlanoSaude.HAPVIDA);
        Paciente paciente2 = criarObjetoPaciente();
        repositorio.salvarDadosGeraisUsuario(paciente1);
        repositorio.salvarDadosGeraisUsuario(paciente2);

        Path arquivoIndice = caminhoTemporario.resolve("indice_usuarios.txt");

        Path caminhoPaciente1 = caminhoTemporario.resolve("pacientes").resolve(paciente1.getCPF());
        Path arquivoDadosPaciente1 = caminhoPaciente1.resolve("dados.txt");

        byte[] arquivoIndiceAntes = Files.readAllBytes(arquivoIndice);
        byte[] arquivoPaciente1 = Files.readAllBytes(arquivoDadosPaciente1);

        paciente1.alterarEmail("arthur@gmail.com");
        IllegalArgumentException excecao = assertThrows(
            IllegalArgumentException.class, 
            () -> repositorio.atualizarDadosGeraisUsuario(paciente1)
        );

        byte[] arquivoIndiceDepois = Files.readAllBytes(arquivoIndice);
        byte[] arquivoPaciente1Depois = Files.readAllBytes(arquivoDadosPaciente1);
        assertEquals("O e-mail informado já pertence a outro usuário.", excecao.getMessage());
        assertArrayEquals(arquivoIndiceDepois, arquivoIndiceAntes);
        assertArrayEquals(arquivoPaciente1Depois, arquivoPaciente1);
    }

    @Test 
    void deveImpedirAtualizacaoDeEmailDiferentePorMaiusculasQuandoHaOutroUsuarioCadastrado() throws IOException{
        Paciente paciente1 = new Paciente("Arthur", "arthur123@gmail.com", "123Abcd!", "99670793041", "85989860278", Genero.MASCULINO, LocalDate.of(2007, 7, 16), PlanoSaude.HAPVIDA);
        Paciente paciente2 = criarObjetoPaciente();
        repositorio.salvarDadosGeraisUsuario(paciente1);
        repositorio.salvarDadosGeraisUsuario(paciente2);

        Path arquivoIndice = caminhoTemporario.resolve("indice_usuarios.txt");

        Path caminhoPaciente1 = caminhoTemporario.resolve("pacientes").resolve(paciente1.getCPF());
        Path arquivoDadosPaciente1 = caminhoPaciente1.resolve("dados.txt");

        byte[] arquivoIndiceAntes = Files.readAllBytes(arquivoIndice);
        byte[] arquivoPaciente1 = Files.readAllBytes(arquivoDadosPaciente1);

        paciente1.alterarEmail("Arthur@gmail.com");
        IllegalArgumentException excecao = assertThrows(
            IllegalArgumentException.class, 
            () -> repositorio.atualizarDadosGeraisUsuario(paciente1)
        );

        byte[] arquivoIndiceDepois = Files.readAllBytes(arquivoIndice);
        byte[] arquivoPaciente1Depois = Files.readAllBytes(arquivoDadosPaciente1);
        assertEquals("O e-mail informado já pertence a outro usuário.", excecao.getMessage());
        assertArrayEquals(arquivoIndiceDepois, arquivoIndiceAntes);
        assertArrayEquals(arquivoPaciente1Depois, arquivoPaciente1);
    }

    @Test 
    void deveImpedirAtualizacaoDeDadosQuandoUsuarioNaoCadastrado() throws IOException{
        Paciente paciente = criarObjetoPaciente();
        paciente.alterarNomeUsuario("Marcelo");
        IllegalArgumentException excecao = assertThrows(
            IllegalArgumentException.class, 
            () -> repositorio.atualizarDadosGeraisUsuario(paciente)
        );
        assertEquals("Usuário não encontrado no índice.",excecao.getMessage());
    }

    @Test 
    void deveImpedirAtualizacaoDeDadosQuandoUsuarioForNull() throws IOException{
        IllegalArgumentException excecao = assertThrows(
            IllegalArgumentException.class,
            () -> repositorio.atualizarDadosGeraisUsuario(null)
        );
        assertEquals("Usuário não informado.", excecao.getMessage());
    }

    @Test
    void deveRetornarObjetoUsuarioCadastradoPeloCPF() throws IOException{
        Usuario medico = criarObjetoMedico();
        String cpfMedico = medico.getCPF();
        Usuario paciente = criarObjetoPaciente();
        String cpfPaciente = paciente.getCPF();
        repositorio.salvarDadosGeraisUsuario(medico);
        repositorio.salvarDadosGeraisUsuario(paciente);
        Usuario medicoRecuperado = repositorio.buscarPorCPF(cpfMedico);
        Usuario pacienteRecuperado = repositorio.buscarPorCPF(cpfPaciente);
        assertTrue(medicoRecuperado instanceof Medico, "Deveria retornar um objeto da classe Medico");
        assertTrue(medico.getEmail().equals(medicoRecuperado.getEmail()), "Os objetos deveriam ter a mesma informação");
        assertTrue(pacienteRecuperado instanceof Paciente, "Deveria retornar um objeto da classe Paciente");
        assertTrue(paciente.getEmail().equals(pacienteRecuperado.getEmail()), "Os objetos deveriam ter a mesma informação");
    }

    private static Stream<Arguments> cpfsInvalidos(){
        return Stream.of(
            Arguments.of(""),
            Arguments.of("  "),
            Arguments.of((String)null)
        );
    }

    @ParameterizedTest
    @MethodSource("cpfsInvalidos")
    void deveLancarExcecaoAoTentarReconstruirUsuarioComCPFInvalido(String cpf) throws IOException{
        Usuario usuario = criarObjetoPaciente();
        repositorio.salvarDadosGeraisUsuario(usuario);
        IllegalArgumentException excecao = assertThrows(
            IllegalArgumentException.class, 
            () -> repositorio.buscarPorCPF(cpf)
        );
        assertEquals("CPF não informado.", excecao.getMessage());
    }

    @Test
    void deveRetornarNullQuandoUsuarioNaoEstaCadastrado() throws IOException{
        Usuario usuario = criarObjetoMedico();
        repositorio.salvarDadosGeraisUsuario(usuario);
        Usuario usuarioRecuperado = repositorio.buscarPorCPF("98521612028");
        assertNull(usuarioRecuperado);
    }
}
