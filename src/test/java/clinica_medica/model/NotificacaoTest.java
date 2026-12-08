package clinica_medica.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.UUID;

import clinica_medica.exceptions.DadosInvalidosException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;

public class NotificacaoTest {

    private Paciente paciente;
    private Notificacao notificacao;

    @BeforeEach
    void inicializarObjetos(){
        paciente = new Paciente(
            "Maria",
            "maria@gmail.com",
            "123Abcd!",
            "02654235114",
            "85989860278",
            Genero.FEMININO,
            LocalDate.of(2007, 12, 4),
            PlanoSaude.HAPVIDA
        );

        notificacao = new Notificacao(
            paciente, 
            "Consulta agendada para amanhã às 10h.");
    }

    @Test
    @DisplayName("Caso Feliz: Deve criar a notificação corretamente e as validações não vão lançar nenhuma exceção")
    void deveCriarNotificacaoQuandoDadosValidos() {
        assertNotNull(notificacao);
        assertEquals(paciente, notificacao.getDestinatario());
        assertEquals("Consulta agendada para amanhã às 10h.", notificacao.getMensagem());
        assertFalse(notificacao.isLida());
    }

    @Test 
    @DisplayName("Caso Limite: Verifica se a exceção é lançada, caso o destinatário seja null")
    void deveLancarExcecaoQuandoDestinatarioNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> new Notificacao(null, "Mensagem de teste")
        );
        assertEquals("Destinatário não informado!", excecao.getMessage());
    }

    @Test 
    @DisplayName("Caso Limite: Verifica se a exceção é lançada, caso a mensagem seja null")
    void deveLancarExcecaoQuandoMensagemNull() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> new Notificacao(paciente, null)
        );
        assertEquals("Mensagem não informada!", excecao.getMessage());
    }

    @Test 
    @DisplayName("Caso Limite: Verifica se a exceção é lançada, caso a mensagem seja vazia")
    void deveLancarExcecaoQuandoMensagemVazia() {
        DadosInvalidosException excecao = assertThrows(DadosInvalidosException.class, 
            () -> new Notificacao(paciente, "   ")
        );
        assertEquals("Mensagem não informada!", excecao.getMessage());
    }

    @Test 
    @DisplayName("Caso Feliz: Deve marcar a notificação como lida")
    void deveMarcarNotificacaoComoLida(){
        notificacao.marcarComoLida();
        assertTrue(notificacao.isLida());
    }

    @Test
    @DisplayName("Caso Feliz: Deve marcar a notificação como não lida, revertendo a marcação anterior")
    void deveMarcarNotificacaoComoNaoLida(){
        notificacao.marcarComoLida();
        assertTrue(notificacao.isLida());

        notificacao.marcarComoNaoLida();
        assertFalse(notificacao.isLida());
    }
        
}
