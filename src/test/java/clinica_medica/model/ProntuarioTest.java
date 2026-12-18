package clinica_medica.model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.CardioLogia;

public class ProntuarioTest {

    private static final LocalDate DATA = LocalDate.now().plusDays(1);

    private Medico medico;
    private Paciente paciente;
    private Prontuario prontuario;

    @BeforeEach
    void inicializarObjetos() {
        medico = new Medico(
            "João",
            "joao@gmail.com",
            "123Abcd!",
            "11144477735",
            "85989860278",
            Genero.MASCULINO,
            new CardioLogia(),
            new HashSet<>(Set.of(PlanoSaude.NAO_TENHO, PlanoSaude.HAPVIDA)),
            new BigDecimal("150.00")
        );

        paciente = new Paciente(
            "Arthur",
            "arthur@gmail.com",
            "123Abcd!",
            "52998224725",
            "85989860278",
            Genero.MASCULINO,
            LocalDate.of(2000, 5, 10),
            PlanoSaude.NAO_TENHO
        );

        prontuario = new Prontuario();
    }

    private Consulta consultaRealizada(LocalDate data) {
        Consulta consulta = new Consulta(medico, paciente, data, new BigDecimal("150.00"));
        consulta.realizarConsulta("dor de cabeça", "enxaqueca", "repouso",
                "dipirona", "ressonância", "retornar em 7 dias");
        return consulta;
    }

    private RegistroClinico registroRestaurado(LocalDate data) {
        return RegistroClinico.restaurar(
            "11144477735", "52998224725", "João", data,
            "dor de cabeça", "enxaqueca", "repouso",
            "dipirona", "ressonância", "retornar em 7 dias",
            new BigDecimal("150.00")
        );
    }

    @Test
    @DisplayName("Caso Feliz: Deve começar vazio")
    void deveComecarVazio() {
        assertTrue(prontuario.getRegistros().isEmpty());
    }

    @Test
    @DisplayName("Caso Feliz: Deve adicionar uma consulta realizada")
    void deveAdicionarConsultaRealizada() {
        prontuario.adicionarConsulta(consultaRealizada(DATA));

        List<RegistroClinico> registros = prontuario.getRegistros();
        assertEquals(1, registros.size());
        assertEquals(DATA, registros.get(0).getData());
        assertEquals("enxaqueca", registros.get(0).getDiagnostico());
    }

    @Test
    @DisplayName("Caso Feliz: Deve aceitar consultas de datas diferentes e manter a ordem de inserção")
    void deveAceitarConsultasDeDatasDiferentes() {
        prontuario.adicionarConsulta(consultaRealizada(DATA));
        prontuario.adicionarConsulta(consultaRealizada(DATA.plusDays(1)));

        List<RegistroClinico> registros = prontuario.getRegistros();
        assertEquals(2, registros.size());
        assertEquals(DATA, registros.get(0).getData());
        assertEquals(DATA.plusDays(1), registros.get(1).getData());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta for null")
    void deveLancarExcecaoQuandoConsultaNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> prontuario.adicionarConsulta(null)
        );
        assertEquals("A consulta não pode estar vazia!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta não foi realizada")
    void deveLancarExcecaoQuandoConsultaNaoRealizada() {
        Consulta agendada = new Consulta(medico, paciente, DATA, new BigDecimal("150.00"));

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> prontuario.adicionarConsulta(agendada)
        );
        assertEquals("Não é possível registrar uma consulta não realizada!", excecao.getMessage());
        assertTrue(prontuario.getRegistros().isEmpty());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao adicionar a mesma consulta duas vezes")
    void deveLancarExcecaoQuandoMesmaConsultaDuasVezes() {
        Consulta consulta = consultaRealizada(DATA);
        prontuario.adicionarConsulta(consulta);

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> prontuario.adicionarConsulta(consulta)
        );
        assertEquals("Essa consulta já foi adicionada ao prontuário!", excecao.getMessage());
        assertEquals(1, prontuario.getRegistros().size());
    }

    @Test
    @DisplayName("Caso Limite: Deve detectar duplicata mesmo quando a consulta é outro objeto com os mesmos dados")
    void deveLancarExcecaoQuandoConsultaDuplicadaEmOutroObjeto() {
        Consulta original = consultaRealizada(DATA);
        Consulta copia = consultaRealizada(DATA);
        prontuario.adicionarConsulta(original);

        assertNotSame(original, copia);
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> prontuario.adicionarConsulta(copia)
        );
        assertEquals("Essa consulta já foi adicionada ao prontuário!", excecao.getMessage());
        assertEquals(1, prontuario.getRegistros().size());
    }

    @Test
    @DisplayName("Caso Feliz: Deve adicionar um registro restaurado do arquivo")
    void deveAdicionarRegistroRestaurado() {
        prontuario.adicionarRegistro(registroRestaurado(DATA));

        assertEquals(1, prontuario.getRegistros().size());
        assertEquals(DATA, prontuario.getRegistros().get(0).getData());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando o registro for null")
    void deveLancarExcecaoQuandoRegistroNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> prontuario.adicionarRegistro(null)
        );
        assertEquals("O registro não pode estar vazio!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao adicionar um registro igual a um já existente")
    void deveLancarExcecaoQuandoRegistroDuplicado() {
        prontuario.adicionarConsulta(consultaRealizada(DATA));

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> prontuario.adicionarRegistro(registroRestaurado(DATA))
        );
        assertEquals("Essa consulta já foi adicionada ao prontuário!", excecao.getMessage());
        assertEquals(1, prontuario.getRegistros().size());
    }

    @Test
    @DisplayName("Caso Limite: A lista devolvida não pode ser alterada por quem a recebe")
    void deveDevolverListaImutavel() {
        prontuario.adicionarConsulta(consultaRealizada(DATA));
        List<RegistroClinico> registros = prontuario.getRegistros();
        RegistroClinico outro = registroRestaurado(DATA.plusDays(1));

        assertThrows(UnsupportedOperationException.class, () -> registros.add(outro));
        assertEquals(1, prontuario.getRegistros().size());
    }

    @Test
    @DisplayName("Caso Limite: A lista devolvida é uma cópia e não acompanha novas inclusões")
    void deveDevolverCopiaDosRegistros() {
        prontuario.adicionarConsulta(consultaRealizada(DATA));
        List<RegistroClinico> antes = prontuario.getRegistros();

        prontuario.adicionarConsulta(consultaRealizada(DATA.plusDays(1)));

        assertEquals(1, antes.size());
        assertEquals(2, prontuario.getRegistros().size());
    }
}