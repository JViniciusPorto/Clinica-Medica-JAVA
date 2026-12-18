package clinica_medica.ui.controller;

import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.view.EstatisticasView;

/** Disponível para paciente e médico; cálculos feitos pelo EstatisticasService. */
public class EstatisticasController extends ControladorBase {

    public EstatisticasController(ContextoSistema ctx, Navegador nav) {
        super(ctx, nav);
        try {
            renderizar(new EstatisticasView().construir(ctx.carregarEstatisticas()));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    @Override
    public String titulo() {
        return "Estatísticas da clínica";
    }

    @Override
    public String chaveMenu() {
        return "estatisticas";
    }
}
