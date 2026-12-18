package clinica_medica.ui.controller;

import java.util.Comparator;
import java.util.List;

import clinica_medica.model.Notificacao;
import clinica_medica.model.Paciente;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.view.NotificacoesView;

/** Notificações do paciente (criadas pelo ConsultaService, p.ex. na promoção da lista de espera). */
public class NotificacoesController extends ControladorBase {
    private final NotificacoesView view = new NotificacoesView();
    private boolean somenteNaoLidas;

    public NotificacoesController(ContextoSistema ctx, Navegador nav) {
        super(ctx, nav);
        if (ctx.autenticadoComoMedico()) {
            renderizar(view.vazioMedico());
        } else {
            atualizar();
        }
    }

    @Override
    public String titulo() {
        return "Notificações";
    }

    @Override
    public String chaveMenu() {
        return "notificacoes";
    }

    private void atualizar() {
        try {
            Paciente paciente = ctx.pacienteAutenticado();
            List<Notificacao> todas = ctx.notificacaoService.listarPorPaciente(paciente).stream()
                    .sorted(Comparator.comparing(Notificacao::getCriadaEm).reversed()).toList();
            int naoLidas = (int) todas.stream().filter(n -> !n.isLida()).count();
            List<Notificacao> exibidas = somenteNaoLidas ? todas.stream().filter(n -> !n.isLida()).toList() : todas;

            renderizar(view.construir(exibidas, naoLidas, somenteNaoLidas,
                    filtro -> { somenteNaoLidas = filtro; atualizar(); },
                    this::marcarTodas, this::abrir));
            nav.atualizarSino();
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    private void abrir(Notificacao notificacao) {
        try {
            ctx.notificacaoService.marcarComoLida(ctx.pacienteAutenticado(), notificacao.getId());
        } catch (RuntimeException erro) {
            falha(erro);
        }
        atualizar();
    }

    private void marcarTodas() {
        try {
            Paciente paciente = ctx.pacienteAutenticado();
            for (Notificacao n : ctx.notificacaoService.listarNaoLidas(paciente)) {
                ctx.notificacaoService.marcarComoLida(paciente, n.getId());
            }
        } catch (RuntimeException erro) {
            falha(erro);
        }
        atualizar();
    }
}
