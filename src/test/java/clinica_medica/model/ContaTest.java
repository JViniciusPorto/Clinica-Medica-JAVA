package clinica_medica.model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import clinica_medica.exceptions.ContaInvalidaException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.enums.SituacaoPagamento;
import clinica_medica.model.especialidade.CardioLogia;

public class ContaTest {

    private Medico medico;
    private Paciente paciente;
    private Consulta consultaRealizada;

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

        consultaRealizada = criarConsultaRealizada(paciente, new BigDecimal("150.00"));
    }

    private Consulta criarConsultaRealizada(Paciente p, BigDecimal valor) {
        Consulta consulta = new Consulta(medico, p, LocalDate.now(), valor);
        consulta.realizarConsulta("dor de cabeça", "enxaqueca", "repouso",
                "dipirona", "ressonância", "retornar em 7 dias");
        return consulta;
    }

    // ---------- criação ----------

    @Test
    @DisplayName("Caso Feliz: Deve criar a conta como PENDENTE, com o valor da consulta e sem data de pagamento")
    void deveCriarContaPendenteQuandoDadosValidos() {
        Conta conta = new Conta(paciente, consultaRealizada);

        assertEquals(paciente, conta.getPaciente());
        assertEquals(consultaRealizada, conta.getConsulta());
        assertEquals(new BigDecimal("150.00"), conta.getValor());
        assertEquals(SituacaoPagamento.PENDENTE, conta.getSituacao());
        assertNull(conta.getDataPagamento());
        assertFalse(conta.estaPaga());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando o paciente for null")
    void deveLancarExcecaoQuandoPacienteNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> new Conta(null, consultaRealizada)
        );
        assertEquals("Paciente não informado!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta for null")
    void deveLancarExcecaoQuandoConsultaNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> new Conta(paciente, null)
        );
        assertEquals("Consulta não informada!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta ainda estiver agendada")
    void deveLancarExcecaoQuandoConsultaAgendada() {
        Consulta agendada = new Consulta(medico, paciente, LocalDate.now(), new BigDecimal("150.00"));

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> new Conta(paciente, agendada)
        );
        assertEquals("Só é possível gerar conta de consulta realizada!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta estiver cancelada")
    void deveLancarExcecaoQuandoConsultaCancelada() {
        Consulta cancelada = new Consulta(medico, paciente, LocalDate.now(), new BigDecimal("150.00"));
        cancelada.cancelarConsulta();

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> new Conta(paciente, cancelada)
        );
        assertEquals("Só é possível gerar conta de consulta realizada!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta pertencer a outro paciente")
    void deveLancarExcecaoQuandoConsultaDeOutroPaciente() {
        Paciente outro = new Paciente(
            "Carla",
            "carla@gmail.com",
            "123Abcd!",
            "12345678909",
            "85989860280",
            Genero.FEMININO,
            LocalDate.of(1990, 3, 20),
            PlanoSaude.NAO_TENHO
        );

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> new Conta(outro, consultaRealizada)
        );
        assertEquals("A consulta não pertence a este paciente!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando o valor da consulta for zero")
    void deveLancarExcecaoQuandoValorZero() {
        Consulta gratuita = criarConsultaRealizada(paciente, new BigDecimal("0.00"));

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> new Conta(paciente, gratuita)
        );
        assertEquals("O valor da conta deve ser maior que zero!", excecao.getMessage());
    }

    // ---------- pagamento ----------

    @Test
    @DisplayName("Caso Feliz: Deve marcar a conta como PAGA e registrar a data de hoje")
    void devePagarContaPendente() {
        Conta conta = new Conta(paciente, consultaRealizada);

        conta.pagar();

        assertEquals(SituacaoPagamento.PAGA, conta.getSituacao());
        assertEquals(LocalDate.now(), conta.getDataPagamento());
        assertTrue(conta.estaPaga());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao pagar uma conta que já foi paga")
    void deveLancarExcecaoQuandoPagarContaJaPaga() {
        Conta conta = new Conta(paciente, consultaRealizada);
        conta.pagar();

        ContaInvalidaException excecao = assertThrows(ContaInvalidaException.class,
            () -> conta.pagar()
        );
        assertEquals("Esta conta já foi paga!", excecao.getMessage());
        assertEquals(SituacaoPagamento.PAGA, conta.getSituacao());
    }

    @Test
    @DisplayName("Caso Feliz: Deve desfazer o pagamento e permitir pagar novamente")
    void deveDesfazerPagamento() {
        Conta conta = new Conta(paciente, consultaRealizada);
        conta.pagar();

        conta.desfazerPagamento();

        assertEquals(SituacaoPagamento.PENDENTE, conta.getSituacao());
        assertNull(conta.getDataPagamento());
        assertFalse(conta.estaPaga());

        conta.pagar();
        assertTrue(conta.estaPaga());
    }

    // ---------- restaurar ----------

    @Test
    @DisplayName("Caso Feliz: Deve restaurar uma conta paga com data de pagamento")
    void deveRestaurarContaPaga() {
        LocalDate hoje = LocalDate.now();

        Conta conta = Conta.restaurar(paciente, consultaRealizada, SituacaoPagamento.PAGA, hoje);

        assertEquals(SituacaoPagamento.PAGA, conta.getSituacao());
        assertEquals(hoje, conta.getDataPagamento());
        assertEquals(new BigDecimal("150.00"), conta.getValor());
    }

    @Test
    @DisplayName("Caso Feliz: Deve restaurar uma conta pendente sem data de pagamento")
    void deveRestaurarContaPendente() {
        Conta conta = Conta.restaurar(paciente, consultaRealizada, SituacaoPagamento.PENDENTE, null);

        assertEquals(SituacaoPagamento.PENDENTE, conta.getSituacao());
        assertNull(conta.getDataPagamento());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar com situação null")
    void deveLancarExcecaoQuandoRestaurarSemSituacao() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> Conta.restaurar(paciente, consultaRealizada, null, null)
        );
        assertEquals("Situação do pagamento não informada!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar conta paga sem data de pagamento")
    void deveLancarExcecaoQuandoRestaurarPagaSemData() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> Conta.restaurar(paciente, consultaRealizada, SituacaoPagamento.PAGA, null)
        );
        assertEquals("Conta paga precisa ter data de pagamento!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar conta pendente com data de pagamento")
    void deveLancarExcecaoQuandoRestaurarPendenteComData() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> Conta.restaurar(paciente, consultaRealizada, SituacaoPagamento.PENDENTE, LocalDate.now())
        );
        assertEquals("Conta pendente não pode ter data de pagamento!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção ao restaurar com data de pagamento no futuro")
    void deveLancarExcecaoQuandoRestaurarComDataFutura() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class,
            () -> Conta.restaurar(paciente, consultaRealizada, SituacaoPagamento.PAGA, LocalDate.now().plusDays(1))
        );
        assertEquals("Data de pagamento no futuro!", excecao.getMessage());
    }
}