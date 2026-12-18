package clinica_medica.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.Usuario;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.CardioLogia;
import clinica_medica.model.especialidade.Especialidade;
import clinica_medica.repository.UsuarioRepository;

public class UsuarioServiceTest {
    @TempDir
    Path caminhoTemporario;

    private UsuarioRepository repositorio;
    private UsuarioService usuarioService;

    @BeforeEach
    void inicializarRepositorio(){
        repositorio = new UsuarioRepository(caminhoTemporario);
    }

    private Paciente criarObjetoPaciente(){
        return new Paciente("Arthur", "arthur@gmail.com", "123Abcd!", "48551799061", "85989860278", Genero.MASCULINO, LocalDate.of(2007,07,16), PlanoSaude.HAPVIDA);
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
    void deveLancarExcecaoCasoObjetoForInicializadoComPathNull(){
        assertThrows(
            NullPointerException.class, 
            () -> usuarioService = new UsuarioService(null)
        );
    }

    @Test
    void deveCadastrarUsuario() throws IOException{
        Usuario paciente = criarObjetoPaciente();
        String cpf = paciente.getCPF();
        usuarioService = new UsuarioService(repositorio);
        usuarioService.cadastrarUsuario(paciente);
        Usuario reconstruido = repositorio.buscarPorCPF(cpf);
        assertNotNull(reconstruido);
    }

    @Test
    void deveRetornarUsuarioAutenticadoAposCadastro() throws IOException{
        Usuario paciente = criarObjetoPaciente();
        String cpf = paciente.getCPF();
        String email = paciente.getEmail();
        String senha = paciente.getSenha();
        usuarioService = new UsuarioService(repositorio);
        usuarioService.cadastrarUsuario(paciente);
        Usuario reconstruido = repositorio.buscarPorCPF(cpf);
        Usuario autenticado = usuarioService.autenticarUsuario(email, senha);
        assertTrue(reconstruido.getCPF().equals(autenticado.getCPF()),"O CPF deveria ser o mesmo para o mesmo usuário");
    }

    @Test
    void deveRetornarNullAoAutenticacaoFalhar() throws IOException{
        Usuario paciente = criarObjetoPaciente();
        String senha = paciente.getSenha();
        usuarioService = new UsuarioService(repositorio);
        usuarioService.cadastrarUsuario(paciente);
        Usuario autenticado = usuarioService.autenticarUsuario("qualquercoisa@gmail.com", senha);
        assertNull(autenticado);
    }

    @Test
    void deveAlterarCorretamenteOsDadosNoArquivo() throws IOException{
        Usuario paciente = criarObjetoPaciente();
        String emailAntigo = paciente.getEmail();
        String senha = paciente.getSenha();
        String cpf = paciente.getCPF();

        usuarioService = new UsuarioService(repositorio);
        usuarioService.cadastrarUsuario(paciente);
        
        Usuario autenticado = usuarioService.autenticarUsuario(emailAntigo, senha);
        assertNotNull(autenticado);

        autenticado.alterarEmail("arthur123@gmail.com");
        String emailNovo = autenticado.getEmail();
        usuarioService.alterarDadosUsuario(autenticado);
        
        autenticado = usuarioService.autenticarUsuario(emailNovo, senha);
        assertEquals(emailNovo, autenticado.getEmail());
        assertEquals(cpf, autenticado.getCPF());
        assertNotEquals(emailAntigo, autenticado.getEmail());
    }

    @Test
    void deveImpedirAlteracaoDeDadosAntesDaAutenticacao() throws IOException{
        Usuario paciente = criarObjetoPaciente();
        usuarioService = new UsuarioService(repositorio);
        usuarioService.cadastrarUsuario(paciente);
        paciente.alterarEmail("arthur123@gmail.com");
        IllegalStateException excecao = assertThrows(
            IllegalStateException.class, 
            () -> usuarioService.alterarDadosUsuario(paciente)
        );

        assertEquals("Não há usuário autenticado para realizar esta operação.", excecao.getMessage());
    }

    @Test
    void deveImpedirAlteracaoDeDadosQuandoUsuarioNull() throws IOException{
        Usuario paciente = criarObjetoPaciente();
        String email = paciente.getEmail();
        String senha = paciente.getSenha();
        usuarioService = new UsuarioService(repositorio);
        usuarioService.cadastrarUsuario(paciente);
        Usuario autenticado = usuarioService.autenticarUsuario(email, senha);
        assertNotNull(autenticado);
        IllegalArgumentException excecao = assertThrows(
            IllegalArgumentException.class, 
            () -> usuarioService.alterarDadosUsuario(null)
        );
        assertEquals("Usuário não informado.",excecao.getMessage());
    }

    @Test
    void deveImpedirAlteracaoDeDadosQuandoNaoForMesmoUsuario() throws IOException{
        Usuario paciente = criarObjetoPaciente();
        String email = paciente.getEmail();
        String senha = paciente.getSenha();
        usuarioService = new UsuarioService(repositorio);
        usuarioService.cadastrarUsuario(paciente);
        Usuario autenticado = usuarioService.autenticarUsuario(email, senha);
        assertNotNull(autenticado);
        Usuario medico = criarObjetoMedico();
        IllegalStateException excecao = assertThrows(
            IllegalStateException.class, 
            () -> usuarioService.alterarDadosUsuario(medico)
        );
        assertEquals("O usuário autenticado só pode alterar os próprios dados.", excecao.getMessage());
    }
}
