package clinica_medica.ui.controller;

import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.view.AvaliacoesMedicoView;

public class AvaliacoesMedicoController extends ControladorBase {

    public AvaliacoesMedicoController(ContextoSistema ctx, Navegador nav) {
        super(ctx, nav);
        try {
            renderizar(new AvaliacoesMedicoView().construir(ctx.resumo(ctx.medicoAutenticado())));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    @Override
    public String titulo() {
        return "Avaliações recebidas";
    }

    @Override
    public String chaveMenu() {
        return "avaliacoes";
    }
}
