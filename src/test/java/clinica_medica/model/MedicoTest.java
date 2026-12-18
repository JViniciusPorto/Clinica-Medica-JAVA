package clinica_medica.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.exceptions.EspecialidadeErradaException;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.CardioLogia;
import clinica_medica.model.especialidade.Dermatologia;
import clinica_medica.model.especialidade.Especialidade;

public class MedicoTest {
    @Test 
    void deveCriarObjetoDeMedicoQuandoDadosValidos(){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        planos.add(PlanoSaude.HAPVIDA);
        BigDecimal valorBase = new BigDecimal("100.0");
        Medico medico = new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, new CardioLogia(), planos, valorBase);
        assertNotNull(medico);
        assertEquals(true, medico.getEspecialidade() instanceof CardioLogia);
        assertEquals(true, medico.getPlanosAceitos().contains(PlanoSaude.NAO_TENHO));
        assertEquals(true, medico.getPlanosAceitos().containsAll(planos));
        assertEquals(valorBase, medico.getValorBase());
    }

    @Test 
    void deveLancarExcecaoQuandoEspecialidadeNull(){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        planos.add(PlanoSaude.HAPVIDA);
        BigDecimal valorBase = new BigDecimal("100.0");
        assertThrows(
            DadosInvalidosException.class, 
            () -> new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, null, planos, valorBase)
        );
    }

    static Stream<Arguments> planosComDadosInvalidos(){
        Set<PlanoSaude> planosComNull = new HashSet<>();
        planosComNull.add(null);
        return Stream.of(
            Arguments.of((Set<PlanoSaude>)null),
            Arguments.of(planosComNull)
        );
    }

    @ParameterizedTest 
    @MethodSource("planosComDadosInvalidos")
    void deveLancarExcecaoQuandoPlanosAceitosComDadosInvalidos(Set<PlanoSaude> planos){
        BigDecimal valorBase = new BigDecimal("100.0");
        assertThrows(
            DadosInvalidosException.class, 
            () -> new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, new CardioLogia(), planos, valorBase)
        );
    }

    @Test 
    void deveLancarExcecaoQuandoEspecialidadeNaoAceitaPlanoSaude(){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        planos.add(PlanoSaude.HAPVIDA);
        BigDecimal valorBase = new BigDecimal("100.0");
        assertThrows(
            EspecialidadeErradaException.class, 
            () -> new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, new Dermatologia(), planos, valorBase)
        );
    }

    static Stream<Arguments> valoresInvalidos(){
        return Stream.of(
            Arguments.of((BigDecimal)null),
            Arguments.of(BigDecimal.ZERO),
            Arguments.of(new BigDecimal("-100.0"))
        );
    }

    @ParameterizedTest 
    @MethodSource("valoresInvalidos")
    void deveLancarExcecaoQuandoValorBaseInvalido(BigDecimal valorBase){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        planos.add(PlanoSaude.HAPVIDA);
        assertThrows(
            DadosInvalidosException.class, 
            () -> new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, new CardioLogia(), planos, valorBase)
        );
    }

    @Test 
    void deveAdicionarPlanoSaudeERetornarBooleanoQuandoValido(){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        BigDecimal valorBase = new BigDecimal("100.0");
        Medico medico = new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, new Dermatologia(), planos, valorBase);
        assertEquals(true, medico.adicionarPlanoAceito(PlanoSaude.UNIMED));
        assertEquals(false, medico.adicionarPlanoAceito(PlanoSaude.BRADESCO));
        assertEquals(false, medico.adicionarPlanoAceito(PlanoSaude.HAPVIDA));
    }

    @Test 
    void deveLancarExcecaoQuandoAdicionarPlanoNull(){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        BigDecimal valorBase = new BigDecimal("100.0");
        Medico medico = new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, new Dermatologia(), planos, valorBase);
        assertThrows(
            DadosInvalidosException.class, 
            () -> medico.adicionarPlanoAceito(null)
        );
    }

    @Test 
    void deveRemoverPlanoSaudeQuandoValido(){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        BigDecimal valorBase = new BigDecimal("100.0");
        Medico medico = new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, new Dermatologia(), planos, valorBase);
        assertEquals(false, medico.removerPlano(PlanoSaude.IPM));
        assertEquals(true, medico.removerPlano(PlanoSaude.BRADESCO));
    }
    
    static  Stream<Arguments> planosRemoverInvalido(){
        return Stream.of(
            Arguments.of((PlanoSaude)null),
            Arguments.of(PlanoSaude.NAO_TENHO)
        );
    }

    @ParameterizedTest
    @MethodSource("planosRemoverInvalido") 
    void deveLancarExcecaoQuandoRemoverPlanoInvalido(PlanoSaude plano){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        BigDecimal valorBase = new BigDecimal("100.0");
        Medico medico = new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, new Dermatologia(), planos, valorBase);
        assertThrows(
            DadosInvalidosException.class,
            () -> medico.removerPlano(plano)
        );
    }

    @Test 
    void deveCriarObjetoQuandoUsadoSenhaHash(){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        planos.add(PlanoSaude.HAPVIDA);
        BigDecimal valorBase = new BigDecimal("100.0");
        
        assertDoesNotThrow(
            () -> new Medico("Arthur", "arthur@gmail.com", null, "31689702044", "85989860278", Genero.MASCULINO, "senha-hash", new CardioLogia(), planos, valorBase)
        );

        Medico medico = new Medico("Arthur", "arthur@gmail.com", null, "31689702044", "85989860278", Genero.MASCULINO, "senha-hash", new CardioLogia(), planos, valorBase);
        assertNull(medico.getSenha());
        assertEquals("senha-hash", medico.getSenhaHash());
    }

    static Stream<Arguments> inicializacoesInvalidas(){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        planos.add(PlanoSaude.HAPVIDA);
        BigDecimal valorBase = new BigDecimal("100.0");
        
        return Stream.of(
            Arguments.of("Arthur","arthur@gmail.com","123Abcd!","31689702044","85989860278",Genero.MASCULINO,"senha-hash",new CardioLogia(),planos,valorBase),
            Arguments.of("Arthur","arthur@gmail.com",null,"31689702044","85989860278",Genero.MASCULINO,null,new CardioLogia(),planos,valorBase),
            Arguments.of("Arthur","arthur@gmail.com",null,"31689702044","85989860278",Genero.MASCULINO,"    ",new CardioLogia(),planos,valorBase),
            Arguments.of("Arthur","arthur@gmail.com",null,"31689702044","85989860278",Genero.MASCULINO,"",new CardioLogia(),planos,valorBase)
        );
    }

    @ParameterizedTest 
    @MethodSource("inicializacoesInvalidas")
    void deveLancarExcecaoQuandoIncializacaoInvalida(String nome, String email, String senha, String cpf, String telefone, Genero genero, String senhaHash, Especialidade especialidade, Set<PlanoSaude> planos, BigDecimal valorBase){
        assertThrows(
            DadosInvalidosException.class, 
            () -> new Medico(nome, email, senha, cpf, telefone, genero, senhaHash, especialidade, planos, valorBase)
        );
    }

    @Test
    @DisplayName("Caso Feliz: Adiciona Corretamente uma avaliação a um médico, no qual a avaliação pertence ao médico")
    void deveAdicionarAvaliacaoCorretamente(){
        Medico medico = instanciarMedico();
        Avaliacao avaliacao = new Avaliacao(instanciarConsulta(), "Muito Bom!", 5);
        assertDoesNotThrow(
            () -> medico.adicionarAvaliacao(avaliacao)
        );
    }
    private static Medico instanciarMedico(){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        planos.add(PlanoSaude.HAPVIDA);
        BigDecimal valorBase = new BigDecimal("100.0");
        return new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, new CardioLogia(), planos, valorBase);
    }

    private static Paciente instanciarPaciente(){
        return new Paciente("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, LocalDate.of(2007, 7, 16), PlanoSaude.NAO_TENHO);
    }

    private static Consulta instanciarConsulta(){
        Consulta consulta = new Consulta(instanciarMedico(), instanciarPaciente(), LocalDate.of(2026,12,31), new BigDecimal("100.0"));
        consulta.realizarConsulta("a", "b", "c", "d", "e", "f");
        return consulta;
    }
    //o segundo argumento é inválido quando a avaliação pertence à outro médico
    //e não que ela esteja sendo instanciada de forma incorreta
    static Stream<Arguments> avaliacoesInvalidas(){
        return Stream.of(
            Arguments.of((Avaliacao)null),
            Arguments.of(new Avaliacao(instanciarConsulta(), "Muito bom!", 5))
        );
    }
    @ParameterizedTest 
    @MethodSource("avaliacoesInvalidas")
    void deveLancarExcecaoQuandoAdicionarAvaliacaoInvalida(Avaliacao avaliacao){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        planos.add(PlanoSaude.HAPVIDA);
        BigDecimal valorBase = new BigDecimal("100.0");
        Medico medico = new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "26810925074", "85989860278", Genero.MASCULINO, new CardioLogia(), planos, valorBase);
    
        assertThrows(
            DadosInvalidosException.class, 
            () -> medico.adicionarAvaliacao(avaliacao)
        );
    }

    @Test 
    void deveRemoverCorretamenteUmaAvaliacaoDeUmMedico(){
        Medico medico = instanciarMedico();
        Avaliacao avaliacao = new Avaliacao(instanciarConsulta(), "Muito Bom!", 5);
        medico.adicionarAvaliacao(avaliacao);
        assertDoesNotThrow(
            () -> medico.reverterAdicaoAvaliacao(avaliacao)
        );
    }

    @ParameterizedTest 
    @MethodSource("avaliacoesInvalidas")
    void deveImpedirRemocaoDeAvaliacaoQuandoParametroInvalido(Avaliacao avaliacao){
        Set<PlanoSaude> planos = new HashSet<>();
        planos.add(PlanoSaude.BRADESCO);
        planos.add(PlanoSaude.HAPVIDA);
        BigDecimal valorBase = new BigDecimal("100.0");
        Medico medico = new Medico("Arthur", "arthur@gmail.com", "123Abcd!", "26810925074", "85989860278", Genero.MASCULINO, new CardioLogia(), planos, valorBase);
    
        assertThrows(
            DadosInvalidosException.class, 
            () -> medico.reverterAdicaoAvaliacao(avaliacao)
        );
    }

    @Test 
    void deveImpedirRemocaoDeAvaliacaoQuandoAvaliacaoNaoFoiAdicionada(){
        Medico medico = instanciarMedico();
        Avaliacao avaliacao = new Avaliacao(instanciarConsulta(), "Muito Bom", 5);
        assertThrows(
            DadosInvalidosException.class, 
            () -> medico.reverterAdicaoAvaliacao(avaliacao)
        );
    }
}
