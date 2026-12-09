package clinica_medica.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.CardioLogia;

public class AvaliacaoTest {
    private static Medico criarObjetoMedico(){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        planos.add(PlanoSaude.HAPVIDA);
        BigDecimal valorBase = new BigDecimal("100.0");
        return new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, new CardioLogia(), planos, valorBase);
    }

    private static Paciente criarObjetoPaciente(){
        return new Paciente("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, LocalDate.of(2007, 7, 16), PlanoSaude.NAO_TENHO);
    }

    @Test 
    void deveCriarObjetoAvaliacaoQuandoDadosValidos(){
        Consulta consulta = new Consulta(criarObjetoMedico(), criarObjetoPaciente(), LocalDate.of(2026, 12, 31), new BigDecimal("100.0"));
        consulta.realizarConsulta("a", "b", "c", "d", "e", "f");
        assertDoesNotThrow(
            () -> new Avaliacao(consulta, "Muito Bom!", 5)
        );
    }
    //Os 2° e 3° testes são consultas válidas, mas para instanciar uma classe Avaliacao não
    static Stream<Arguments> consultasInvalidas(){
        Consulta agendada = new Consulta(criarObjetoMedico(),criarObjetoPaciente(),LocalDate.of(2026,12,31), new BigDecimal("100.0"));
        Consulta cancelada = new Consulta(criarObjetoMedico(),criarObjetoPaciente(),LocalDate.of(2026,12,31), new BigDecimal("100.0"));
        cancelada.cancelarConsulta();
        return Stream.of(
            Arguments.of((Consulta)null), 
            Arguments.of(agendada),
            Arguments.of(cancelada)
        );
    }

    @ParameterizedTest 
    @MethodSource("consultasInvalidas")
    void deveLancarExcecacaoQuandoConsultaEInvalidaParaAvaliacao(Consulta consulta){
        assertThrows(
            DadosInvalidosException.class, 
            () -> new Avaliacao(consulta, "Muito bom!", 5)
        );
    }
    
    static Stream<Arguments> textoInvalido(){
        return Stream.of(
            Arguments.of((String)null),
            Arguments.of(""),
            Arguments.of(" ")
        );
    }

    @ParameterizedTest 
    @MethodSource("textoInvalido")
    void deveLancarExcecacaoQuandoTextoEInvalido(String texto){
        Consulta consulta = new Consulta(criarObjetoMedico(), criarObjetoPaciente(), LocalDate.of(2026,12,31), new BigDecimal("100.0"));
        consulta.realizarConsulta("texto", "texto", "texto", "texto", "texto", "texto");
        assertThrows(
            DadosInvalidosException.class, 
            () -> new Avaliacao(consulta, texto, 5)
        );
    }

    static Stream<Arguments> notasValidas(){
        return Stream.of(
            Arguments.of(1),
            Arguments.of(2),
            Arguments.of(3),
            Arguments.of(4),
            Arguments.of(5)
        );
    }

    static Stream<Arguments> notasInvalidas(){
        return Stream.of(
            Arguments.of(-1),
            Arguments.of(0),
            Arguments.of(6),
            Arguments.of(7)
        );
    }

    @ParameterizedTest 
    @MethodSource ("notasValidas")
    void naoDeveLancarExcecaoParaNotasValidas(int nota){
        Consulta consulta = new Consulta(criarObjetoMedico(), criarObjetoPaciente(), LocalDate.of(2026,12,31), new BigDecimal("100.0"));
        consulta.realizarConsulta("texto", "texto", "texto", "texto", "texto", "texto");
        assertDoesNotThrow(
            () -> new Avaliacao(consulta, "texto", nota)
        ); 
    }

    @ParameterizedTest
    @MethodSource ("notasInvalidas")
    void deveLancarExcecacaoQuandoNotaInvalida(int nota){
        Consulta consulta = new Consulta(criarObjetoMedico(), criarObjetoPaciente(), LocalDate.of(2026,12,31), new BigDecimal("100.0"));
        consulta.realizarConsulta("texto", "texto", "texto", "texto", "texto", "texto");
        assertThrows(
            DadosInvalidosException.class, 
            () -> new Avaliacao(consulta, "texto", nota)
        );
    }
}
