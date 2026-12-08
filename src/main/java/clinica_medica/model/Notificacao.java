package clinica_medica.model;

import java.time.LocalDateTime;
import java.util.UUID;

import clinica_medica.exceptions.DadosInvalidosException;

public class Notificacao {

    private final String id;
    private final Paciente destinatario;
    private final String mensagem;
    private final LocalDateTime criadaEm;
    private boolean lida;

    public Notificacao(Paciente destinatario, String mensagem) {

        if (destinatario == null) {
            throw new DadosInvalidosException(
                    "Destinatário não informado!");
        }

        if (mensagem == null || mensagem.isBlank()) {
            throw new DadosInvalidosException(
                    "Mensagem não informada!");
        }

        this.id = UUID.randomUUID().toString();
        this.destinatario = destinatario;
        this.mensagem = mensagem;
        this.criadaEm = LocalDateTime.now();
        this.lida = false;
    }

    //construtor que será usado para recontruir notificações a partir dos arquivos de persistência
    public Notificacao(String id, Paciente destinatario, String mensagem, LocalDateTime criadaEm, boolean lida) {

    this.id = id;
    this.destinatario = destinatario;
    this.mensagem = mensagem;
    this.criadaEm = criadaEm;
    this.lida = lida;
    }

    public void marcarComoLida() {
        this.lida = true;
    }

    /**
     * Reverte a marcação como lida quando não foi possível persistir a alteração.
     */
    public void marcarComoNaoLida() {
        this.lida = false;
    }

    public String getId() {
        return id;
    }

    public Paciente getDestinatario() {
        return destinatario;
    }

    public String getMensagem() {
        return mensagem;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }

    public boolean isLida() {
        return lida;
    }
}