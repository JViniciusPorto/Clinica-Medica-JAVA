package clinica_medica.model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.CardioLogia;

public class RegistroClinicoTest {

    private static final LocalDate DATA = LocalDate.now().plusDays(1);

    private Medico medico1;
    private Medico medico2;
    private Paciente paciente;

    @BeforeEach
    void inicializarObjetos() {
        medico1 = new Medico(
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

        medico2 = new Medico(
            "Maria",
            "maria@gmail.com",
            "123Abcd!",
            "02654235114",
            "85989860279",
            Genero.FEMININO,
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
    }

    private Consulta consultaRealizada(Medico medico, LocalDate data) {
        Consulta consulta = new Consulta(medico, paciente, data, new BigDecimal("150.00"));
        consulta.realizarConsulta("dor de cabeça", "enxaqueca", "repouso",
                "dipirona", "ressonância", "retornar em 7 dias");
        return consulta;
    }

    // ---------- de(consulta) ----------

    @Test
    @DisplayName("Caso Feliz: Deve copiar os dados de uma consulta realizada")
    void deveCriarRegistroAPartirDeConsultaRealizada() {
        Consulta consulta = consultaRealizada(medico1, DATA);

        RegistroClinico registro = RegistroClinico.de(consulta);

        assertEquals("11144477735", registro.getCpfMedico());
        assertEquals("52998224725", registro.getCpfPaciente());
        assertEquals("João", registro.getNomeMedico());
        assertEquals(DATA, registro.getData());
        assertEquals("dor de cabeça", registro.getSintomas());
        assertEquals("enxaqueca", registro.getDiagnostico());
        assertEquals("repouso", registro.getTratamento());
        assertEquals("dipirona", registro.getMedicamentos());
        assertEquals("ressonância", registro.getExames());
        assertEquals("retornar em 7 dias", registro.getObservacoes());
        assertEquals(new BigDecimal("150.00"), registro.getValor());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta for null")
    void deveLancarExcecaoQuandoConsultaNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.de(null)
        );
        assertEquals("A consulta não pode estar vazia!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta estiver agendada")
    void deveLancarExcecaoQuandoConsultaAgendada() {
        Consulta agendada = new Consulta(medico1, paciente, DATA, new BigDecimal("150.00"));

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.de(agendada)
        );
        assertEquals("Não é possível registrar uma consulta não realizada!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta estiver cancelada")
    void deveLancarExcecaoQuandoConsultaCancelada() {
        Consulta cancelada = new Consulta(medico1, paciente, DATA, new BigDecimal("150.00"));
        cancelada.cancelarConsulta();

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.de(cancelada)
        );
        assertEquals("Não é possível registrar uma consulta não realizada!", excecao.getMessage());
    }

    // ---------- equals / hashCode ----------

    @Test
    @DisplayName("Caso Feliz: Deve considerar iguais registros do mesmo médico, paciente e data, mesmo vindos de objetos diferentes")
    void deveConsiderarIguaisRegistrosComMesmaChave() {
        Consulta consulta1 = consultaRealizada(medico1, DATA);
        Consulta consulta2 = consultaRealizada(medico1, DATA);

        RegistroClinico registro1 = RegistroClinico.de(consulta1);
        RegistroClinico registro2 = RegistroClinico.de(consulta2);

        assertNotSame(registro1, registro2);
        assertEquals(registro1, registro2);
        assertEquals(registro1.hashCode(), registro2.hashCode());
    }

    @Test
    @DisplayName("Caso Limite: Deve considerar diferentes registros de datas diferentes")
    void deveConsiderarDiferentesRegistrosDeDatasDiferentes() {
        RegistroClinico registro1 = RegistroClinico.de(consultaRealizada(medico1, DATA));
        RegistroClinico registro2 = RegistroClinico.de(consultaRealizada(medico1, DATA.plusDays(1)));

        assertNotEquals(registro1, registro2);
    }

    @Test
    @DisplayName("Caso Limite: Deve considerar diferentes registros de médicos diferentes")
    void deveConsiderarDiferentesRegistrosDeMedicosDiferentes() {
        RegistroClinico registro1 = RegistroClinico.de(consultaRealizada(medico1, DATA));
        RegistroClinico registro2 = RegistroClinico.de(consultaRealizada(medico2, DATA));

        assertNotEquals(registro1, registro2);
    }

    @Test
    @DisplayName("Caso Limite: Não deve ser igual a null nem a outro tipo, e deve ser igual a si mesmo")
    void deveTratarCasosLimiteDoEquals() {
        RegistroClinico registro = RegistroClinico.de(consultaRealizada(medico1, DATA));

        assertEquals(registro, registro);
        assertNotEquals(null, registro);
        assertNotEquals("registro", registro);
    }

    // ---------- restaurar ----------

    @Test
    @DisplayName("Caso Feliz: Deve restaurar um registro com dados válidos")
    void deveRestaurarRegistroValido() {
        RegistroClinico registro = RegistroClinico.restaurar(
            "11144477735", "52998224725", "João", DATA,
            "dor de cabeça", "enxaqueca", "repouso",
            "dipirona", "ressonância", "retornar em 7 dias",
            new BigDecimal("150.00")
        );

        assertEquals("11144477735", registro.getCpfMedico());
        assertEquals("52998224725", registro.getCpfPaciente());
        assertEquals("João", registro.getNomeMedico());
        assertEquals(DATA, registro.getData());
        assertEquals(new BigDecimal("150.00"), registro.getValor());
    }

    @Test
    @DisplayName("Caso Feliz: Deve aceitar valor zero ao restaurar (consulta sem custo)")
    void deveAceitarValorZeroAoRestaurar() {
        RegistroClinico registro = RegistroClinico.restaurar(
            "11144477735", "52998224725", "João", DATA,
            "dor de cabeça", "enxaqueca", "repouso",
            "dipirona", "ressonância", "retornar em 7 dias",
            BigDecimal.ZERO
        );

        assertEquals(0, BigDecimal.ZERO.compareTo(registro.getValor()));
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar com CPF do médico vazio")
    void deveLancarExcecaoQuandoCpfMedicoVazio() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.restaurar(
                "  ", "52998224725", "João", DATA,
                "dor de cabeça", "enxaqueca", "repouso",
                "dipirona", "ressonância", "retornar em 7 dias",
                new BigDecimal("150.00"))
        );
        assertEquals("CPF do médico não pode estar vazio no registro!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar com CPF do paciente null")
    void deveLancarExcecaoQuandoCpfPacienteNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.restaurar(
                "11144477735", null, "João", DATA,
                "dor de cabeça", "enxaqueca", "repouso",
                "dipirona", "ressonância", "retornar em 7 dias",
                new BigDecimal("150.00"))
        );
        assertEquals("CPF do paciente não pode estar vazio no registro!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar com nome do médico vazio")
    void deveLancarExcecaoQuandoNomeMedicoVazio() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.restaurar(
                "11144477735", "52998224725", "", DATA,
                "dor de cabeça", "enxaqueca", "repouso",
                "dipirona", "ressonância", "retornar em 7 dias",
                new BigDecimal("150.00"))
        );
        assertEquals("Nome do médico não pode estar vazio no registro!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar com sintomas vazios")
    void deveLancarExcecaoQuandoSintomasVazios() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.restaurar(
                "11144477735", "52998224725", "João", DATA,
                "", "enxaqueca", "repouso",
                "dipirona", "ressonância", "retornar em 7 dias",
                new BigDecimal("150.00"))
        );
        assertEquals("Sintomas não pode estar vazio no registro!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar com observações null")
    void deveLancarExcecaoQuandoObservacoesNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.restaurar(
                "11144477735", "52998224725", "João", DATA,
                "dor de cabeça", "enxaqueca", "repouso",
                "dipirona", "ressonância", null,
                new BigDecimal("150.00"))
        );
        assertEquals("Observações não pode estar vazio no registro!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar com data null")
    void deveLancarExcecaoQuandoDataNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.restaurar(
                "11144477735", "52998224725", "João", null,
                "dor de cabeça", "enxaqueca", "repouso",
                "dipirona", "ressonância", "retornar em 7 dias",
                new BigDecimal("150.00"))
        );
        assertEquals("Data não informada no registro!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar com valor null")
    void deveLancarExcecaoQuandoValorNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.restaurar(
                "11144477735", "52998224725", "João", DATA,
                "dor de cabeça", "enxaqueca", "repouso",
                "dipirona", "ressonância", "retornar em 7 dias",
                null)
        );
        assertEquals("Valor inválido no registro!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar com valor negativo")
    void deveLancarExcecaoQuandoValorNegativo() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> RegistroClinico.restaurar(
                "11144477735", "52998224725", "João", DATA,
                "dor de cabeça", "enxaqueca", "repouso",
                "dipirona", "ressonância", "retornar em 7 dias",
                new BigDecimal("-1.00"))
        );
        assertEquals("Valor inválido no registro!", excecao.getMessage());
    }
}