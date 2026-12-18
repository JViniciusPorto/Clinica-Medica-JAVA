package clinica_medica.service;

import java.util.List;
import java.util.Objects;

import clinica_medica.exceptions.AcessoNegadoException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.Notificacao;
import clinica_medica.model.Paciente;
import clinica_medica.repository.NotificacaoRepository;

/**
 * Centraliza as operações próprias das notificações.
 * A service que executa uma regra de negócio (por exemplo, ConsultaService)
 * decide quando solicitar uma notificação.
 */
public class NotificacaoService {

    private final NotificacaoRepository notificacoes;

    public NotificacaoService(NotificacaoRepository notificacoes) {
        this.notificacoes = Objects.requireNonNull(
                notificacoes, "NotificacaoRepository não informado.");
    }

    public Notificacao criarNotificacao(Paciente destinatario, String mensagem) {
        if (destinatario == null) {
            throw new DadosInvalidosException("Paciente destinatário não informado!");
        }

        Notificacao notificacao = new Notificacao(destinatario, mensagem);
        notificacoes.salvar(notificacao);
        return notificacao;
    }

    public List<Notificacao> listarPorPaciente(Paciente paciente) {
        validarPaciente(paciente);
        return notificacoes.listarPorPaciente(paciente.getCPF());
    }

    public List<Notificacao> listarNaoLidas(Paciente paciente) {
        validarPaciente(paciente);
        return notificacoes.listarNaoLidas(paciente.getCPF());
    }

    public void marcarComoLida(Paciente paciente, String idNotificacao) {
        validarPaciente(paciente);

        if (idNotificacao == null || idNotificacao.isBlank()) {
            throw new DadosInvalidosException("ID da notificação não informado!");
        }

        Notificacao notificacao = notificacoes.buscarPorId(idNotificacao);

        if (notificacao == null) {
            throw new DadosInvalidosException("Notificação não encontrada!");
        }

        if (!notificacao.getDestinatario().getCPF().equals(paciente.getCPF())) {
            throw new AcessoNegadoException(
                    "Você não pode alterar notificações de outro paciente!");
        }

        if (notificacao.isLida()) {
            return;
        }

        notificacao.marcarComoLida();

        try {
            notificacoes.salvar(notificacao);
        } catch (RuntimeException e) {
            notificacao.marcarComoNaoLida();
            throw e;
        }
    }

    private void validarPaciente(Paciente paciente) {
        if (paciente == null) {
            throw new DadosInvalidosException("Paciente não informado!");
        }
    }
}
