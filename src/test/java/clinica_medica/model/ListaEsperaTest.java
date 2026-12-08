package clinica_medica.model;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.HashSet;

import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.exceptions.EspecialidadeErradaException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.CardioLogia;


public class ListaEsperaTest {
    
    private ListaEspera lista;
    private Medico medico;
    private Paciente paciente1;
    private Paciente paciente2;
    private Paciente paciente3;

    @BeforeEach
    void incializarObjetos(){
        medico = new Medico(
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

        paciente1 = new Paciente(
            "Arthur",
            "arthur@gmail.com",
            "123Abcd!",
            "52998224725",
            "85989860278",
            Genero.MASCULINO,
            LocalDate.of(2000, 5, 10),
            PlanoSaude.NAO_TENHO
        );

        paciente2 = new Paciente(
            "Maria",
            "maria@gmail.com",
            "123Abcd!",
            "02654235114",
            "85989860278",
            Genero.FEMININO,
            LocalDate.of(2007, 12, 4),
            PlanoSaude.HAPVIDA
        );

        paciente3 = new Paciente(
            "Carlos",
            "carlos@gmail.com",
            "123Abcd!",
            "10433218100",
            "85989860278",
            Genero.MASCULINO,
            LocalDate.of(1995, 8, 20),
            PlanoSaude.UNIMED
        );

        lista = new ListaEspera(
            medico,
            LocalDate.now().plusDays(1)
        );
    }

    @Test
    @DisplayName("Caso Feliz: Deve adicionar o paciente na lista de espera corretamente")
    void deveAdicionarPacienteNaLista(){
        lista.adicionarPaciente(paciente1);

        assertEquals(1, lista.tamanho());
        assertTrue(lista.contemPaciente(paciente1));
        assertFalse(lista.estaVazia());
    }

    @Test
    @DisplayName("Caso Limite: Não deve adicionar paciente com plano de saúde inválido para o médico")
    void naoDeveAdicionarPacienteComPlanoInvalidoNaLista(){
        assertThrows(EspecialidadeErradaException.class,
            () -> lista.adicionarPaciente(paciente3));


        assertEquals(0, lista.tamanho());
        assertFalse(lista.contemPaciente(paciente3));
        assertTrue(lista.estaVazia());
    }

    @Test
    @DisplayName("Caso Limite: Deve retornar null quando tentar promover paciente em lista vazia")
    void deveRetornarNullQuandoPromoverListaVazia(){

        Paciente resultado = lista.promoverProximo();

        assertNull(resultado);
    }

    @Test
    @DisplayName("Caso Feliz: Deve promover o primeiro paciente da fila corretamente")
    void devePromoverPrimeiroPacienteDaFila(){

        lista.adicionarPaciente(paciente1);

        Paciente resultado = lista.promoverProximo();

        assertEquals(paciente1, resultado);
        assertTrue(lista.estaVazia());
    }

    @Test
    @DisplayName("Caso Feliz: Deve promover pacientes na ordem FIFO corretamente")
    void naoDeveAdicionarPacienteDuplicado(){

        lista.adicionarPaciente(paciente1);

        assertThrows(
            DadosInvalidosException.class,
            () -> lista.adicionarPaciente(paciente1)
        );
    }

    @Test
    @DisplayName("Caso Limite: Deve preservar a ordem FIFO ao promover pacientes")
    void devePreservarOrdemFIFO(){
        lista.adicionarPaciente(paciente1);
        lista.adicionarPaciente(paciente2);

        assertEquals(paciente1, lista.promoverProximo());
        assertEquals(paciente2, lista.promoverProximo());
    }
}