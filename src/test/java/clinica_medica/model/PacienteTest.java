package clinica_medica.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;

public class PacienteTest {
    private Paciente paciente;
    //Observação:
    //existem testes feitos com base em datas, no entanto, esses testes possuem prazo de 
    //validade, pois podem falhar a longo prazo, por isso é importante que seja analisado
    //se as datas estão sendo passadas corretamente
    @BeforeEach 
    void inicializarObjetoPaciente(){
        paciente = new Paciente("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, LocalDate.of(2007, 7, 16), PlanoSaude.NAO_TENHO);
    }

    @Test
    @DisplayName("Caso Feliz: Deve criar o objeto paciente corretamente e as validações não vão lançar nenhuma exceção")
    void deveCriarPacienteQuandoDadosValidos(){
        Paciente pacienteValido = new Paciente("Arthur", "arthur@gmail.com", "123Abcd!", "31689702044", "85989860278", Genero.MASCULINO, LocalDate.of(2007, 7, 16), PlanoSaude.NAO_TENHO);
        assertNotNull(pacienteValido);
        assertEquals(LocalDate.of(2007, 07, 16),pacienteValido.getDataNascimento());
        assertEquals(PlanoSaude.NAO_TENHO, pacienteValido.getPlanoSaude());
    }

    @Test
    @DisplayName("Caso Limite: Verifica se a exceção é lançada, caso a data de nascimento seja um LocalDate não instanciado")
    void deveLancarExcecaoQuandoDataNascimentoNull(){
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> paciente.alterarDataNascimento(null)
        );
        assertEquals("Data de nascimento não informada!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Verifica se a exceção é lançada, caso a data de nascimento seja superior a data atual") 
    void deveLancarExcecaoCasoDataNascimentoForSuperiorDataAtual(){
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> paciente.alterarDataNascimento(LocalDate.of(2026,12,31))
        );
        assertEquals("Data de nascimento inválida!", excecao.getMessage());
    }

    @Test
    @DisplayName("Caso Limite: Deve alterar a data de nascimento sem lançar nenhuma exceção")
    void deveAlterarDataNascimentoQuandoDadoValido(){
        assertDoesNotThrow(() -> paciente.alterarDataNascimento(LocalDate.of(2016, 10, 16)));
        assertEquals(LocalDate.of(2016, 10, 16), paciente.getDataNascimento());
    }

    @Test
    @DisplayName("Caso Limite: Deve retornar a idade do paciente, quando o objeto foi recém instanciado")
    void deveRetornarIdadePaciente(){
        assertEquals(19, paciente.calcularIdade());
    }

    @Test 
    @DisplayName("Caso Limite: Deve retornar a idade do paciente atualizada, conforme a data de nascimento atribuída")
    void deveRetornarIdadePacienteAtualizadaQuandoDataNascimentoAlterada(){
        paciente.alterarDataNascimento(LocalDate.of(2007,12,16));
        assertEquals(18,paciente.calcularIdade());
    }

    @Test 
    void deveLancarExcecaoQuandoPlanoSaudeNull(){
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> paciente.alterarPlanoSaude(null)
        );
        assertEquals("Plano não informado!", excecao.getMessage());
    }

    @Test 
    void deveCriarObjetoQuandoUsadoSenhaHash(){
        assertDoesNotThrow(
            () -> new Paciente("Arthur","arthur@gmail.com",null,"31689702044","85989860278",Genero.MASCULINO,"senha-hash",LocalDate.of(2007,07,16),PlanoSaude.HAPVIDA)
        );
        Paciente pacienteHash = new Paciente("Arthur","arthur@gmail.com",null,"31689702044","85989860278",Genero.MASCULINO,"senha-hash",LocalDate.of(2007,07,16),PlanoSaude.HAPVIDA);
        assertNull(pacienteHash.getSenha());
        assertEquals("senha-hash", pacienteHash.getSenhaHash());
    }

    static Stream<Arguments> inicializacoesInvalidas(){
        return Stream.of(
            Arguments.of("arthur","arthur@gmail.com","123Abcd!","31689702044","85989860278",Genero.MASCULINO,"senha-hash",LocalDate.of(2007,07,16),PlanoSaude.HAPVIDA),
            Arguments.of("arthur","arthur@gmail.com",null,"31689702044","85989860278",Genero.MASCULINO,null,LocalDate.of(2007,07,16),PlanoSaude.HAPVIDA),
            Arguments.of("arthur","arthur@gmail.com",null,"31689702044","85989860278",Genero.MASCULINO,"    ",LocalDate.of(2007,07,16),PlanoSaude.HAPVIDA),
            Arguments.of("arthur","arthur@gmail.com",null,"31689702044","85989860278",Genero.MASCULINO,"",LocalDate.of(2007,07,16),PlanoSaude.HAPVIDA)   
        );
    }

    @ParameterizedTest 
    @MethodSource("inicializacoesInvalidas")
    void deveLancarExcecaoQuandoIncializacaoInvalida(String nome, String email, String senha, String cpf, String telefone, Genero genero, String senhaHash, LocalDate data, PlanoSaude plano){
        assertThrows(
            DadosInvalidosException.class, 
            () -> new Paciente(nome, email, senha, cpf, telefone, genero, senhaHash, data, plano)
        );
    }

}
