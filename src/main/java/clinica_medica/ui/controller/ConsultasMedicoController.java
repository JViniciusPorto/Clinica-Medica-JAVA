package clinica_medica.ui.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import clinica_medica.model.Consulta;
import clinica_medica.model.ListaEspera;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.view.ConsultasMedicoView;

public class ConsultasMedicoController extends ControladorBase {
    private LocalDate dia;

    public ConsultasMedicoController(ContextoSistema ctx, Navegador nav) {
        this(ctx, nav, LocalDate.now());
    }

    public ConsultasMedicoController(ContextoSistema ctx, Navegador nav, LocalDate dia) {
        super(ctx, nav);
        this.dia = dia;
        atualizar();
    }

    @Override
    public String titulo() {
        return "Consultas do dia";
    }

    @Override
    public String chaveMenu() {
        return "consultas";
    }

    private void atualizar() {
        try {
            Medico medico = ctx.medicoAutenticado();
            List<Consulta> doDia = ctx.consultasDoMedico(medico).stream()
                    .filter(c -> c.getData().equals(dia)).toList();
            ListaEspera fila = ctx.filaDe(medico, dia);
            List<Paciente> espera = fila == null ? new ArrayList<>() : new ArrayList<>(fila.getPacientes());
            renderizar(new ConsultasMedicoView().construir(medico, dia, doDia, espera,
                    novo -> { dia = novo; atualizar(); },
                    c -> nav.irRealizarConsulta(c)));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }
}
