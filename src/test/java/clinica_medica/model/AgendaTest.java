package clinica_medica.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Set;
import java.util.HashSet;

import clinica_medica.exceptions.DadosInvalidosException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.CardioLogia;

public class AgendaTest {
    
    private Medico medico1;
    private Medico medico2;
    private Paciente paciente;
    private Agenda agenda;
    private Consulta consulta;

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
            new HashSet<>(Set.of(
                PlanoSaude.NAO_TENHO,
                PlanoSaude.HAPVIDA
            )),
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
            new HashSet<>(Set.of(
                PlanoSaude.NAO_TENHO,
                PlanoSaude.HAPVIDA
            )),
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
            PlanoSaude.HAPVIDA
        );

        agenda = new Agenda(medico1, LocalDate.of(2027, 6, 15));

        consulta = new Consulta(
            medico1,
            paciente,
            LocalDate.of(2027, 6, 15),
            new BigDecimal("0.00")
        );
        
    }

    @Test
    @DisplayName("Caso Feliz: Deve criar a agenda corretamente e as validações não vão lançar nenhuma exceção")
    void deveCriarAgendaQuandoDadosValidos() {
        assertNotNull(agenda);
        assertEquals(medico1, agenda.getMedico());
        assertEquals(LocalDate.of(2027, 6, 15), agenda.getData());
        assertTrue(agenda.temVaga());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando o médico for null")
    void deveLancarExcecaoQuandoMedicoNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> new Agenda(null, LocalDate.of(2027, 6, 15))
        );
        assertEquals("Médico não informado!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a data for null")
    void deveLancarExcecaoQuandoDataNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> new Agenda(medico1, null)
        );
        assertEquals("Data não informada!", excecao.getMessage());
    }

    @Test 
    @DisplayName("Caso Feliz: Deve ter vagas disponíveis quando a agenda não estiver lotada")
    void deveTerVagasDisponiveisQuandoAgendaNaoLotada() {
        assertTrue(agenda.temVaga());
        assertEquals(2, agenda.vagasDisponiveis());
    }

    @Test
    @DisplayName("Caso Feliz: Deve adicionar consulta quando dados forem válidos")
    void deveAdicionarConsultaQuandoDadosValidos() {
        agenda.adicionarConsulta(consulta);
        assertEquals(1, agenda.getConsultas().size());
        assertTrue(agenda.getConsultas().contains(consulta));
        assertTrue(agenda.temVaga());
        assertEquals(1, agenda.vagasDisponiveis());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta for null")
    void deveLancarExcecaoQuandoConsultaForNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> agenda.adicionarConsulta(null)
        );
        assertEquals("Consulta não informada!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta pertencer a outro médico")
    void deveLancarExcecaoQuandoConsultaPertencerAOtroMedico() {
        Consulta consultaOutroMedico = new Consulta(
            medico2,
            paciente,
            LocalDate.of(2027, 6, 15),
            new BigDecimal("0.00")
        );

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> agenda.adicionarConsulta(consultaOutroMedico)
        );
        assertEquals("A consulta pertence a outro médico!", excecao.getMessage());
    }

    @Test 
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta pertencer a outra data")
    void deveLancarExcecaoQuandoConsultaPertencerAOutraData() {
        Consulta consultaOutraData = new Consulta(
            medico1,
            paciente,
            LocalDate.of(2027, 6, 16),
            new BigDecimal("0.00")
        );

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> agenda.adicionarConsulta(consultaOutraData)
        );
        assertEquals("A consulta pertence a outra data!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a consulta não estiver agendada")
    void deveLancarExcecaoQuandoConsultaNaoEstiverAgendada() {
        Consulta consultaCancelada = new Consulta(
            medico1,
            paciente,
            LocalDate.of(2027, 6, 15),
            new BigDecimal("0.00")
        );
        consultaCancelada.cancelarConsulta();

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> agenda.adicionarConsulta(consultaCancelada)
        );
        assertEquals("Somente consultas agendadas ocupam a agenda!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve lançar exceção quando a agenda estiver lotada")
    void deveLancarExcecaoQuandoAgendaEstiverLotada() {
        Consulta consulta2 = new Consulta(
            medico1,
            paciente,
            LocalDate.of(2027, 6, 15),
            new BigDecimal("0.00")
        );

        agenda.adicionarConsulta(consulta);
        agenda.adicionarConsulta(consulta2);

        Consulta consulta3 = new Consulta(
            medico1,
            paciente,
            LocalDate.of(2027, 6, 15),
            new BigDecimal("0.00")
        );

        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> agenda.adicionarConsulta(consulta3)
        );
        assertEquals("A agenda deste médico está lotada!", excecao.getMessage());
    }


}
