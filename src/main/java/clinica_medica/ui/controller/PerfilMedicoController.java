package clinica_medica.ui.controller;

import clinica_medica.model.Medico;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.view.PerfilMedicoView;

public class PerfilMedicoController extends ControladorBase {

    public PerfilMedicoController(ContextoSistema ctx, Navegador nav, Medico medico) {
        super(ctx, nav);
        try {
            renderizar(new PerfilMedicoView().construir(ctx.resumo(medico), ctx.pacienteAutenticado().getPlanoSaude(),
                    () -> nav.irAgendar(medico), () -> nav.irBuscarMedicos("", null)));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    @Override
    public String titulo() {
        return "Perfil do médico";
    }

    @Override
    public String chaveMenu() {
        return "buscar";
    }
}
