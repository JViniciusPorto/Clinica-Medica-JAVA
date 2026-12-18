package clinica_medica.ui.controller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.RegistroClinico;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Formatos;
import clinica_medica.ui.view.ProntuarioView;

/** O acesso ao prontuário é validado pelo ProntuarioService (paciente: o próprio; médico: quem atende). */
public class ProntuarioController extends ControladorBase {

    public ProntuarioController(ContextoSistema ctx, Navegador nav) {
        super(ctx, nav);
        try {
            Paciente paciente = ctx.pacienteAutenticado();
            List<RegistroClinico> registros = new ArrayList<>(ctx.prontuarioService.consultar(paciente, paciente));
            registros.sort(Comparator.comparing(RegistroClinico::getData).reversed());

            List<ProntuarioView.Item> itens = new ArrayList<>();
            for (RegistroClinico r : registros) {
                Medico medico = ctx.buscarMedico(r.getCpfMedico());
                String especialidade = medico == null ? "—" : Catalogo.rotulo(medico.getEspecialidade());

                // Plano que valeu naquele atendimento (registrado na consulta), não o plano atual
                PlanoSaude plano = ctx.consultasDoPaciente(paciente).stream()
                        .filter(c -> c.getMedico().getCPF().equals(r.getCpfMedico()) && c.getData().equals(r.getData()))
                        .findFirst()
                        .map(c -> ctx.planoDoAtendimento(paciente, c))
                        .orElse(paciente.getPlanoSaude());
                boolean coberto = plano != PlanoSaude.NAO_TENHO;

                itens.add(new ProntuarioView.Item(r, especialidade,
                        coberto ? java.math.BigDecimal.ZERO : r.getValor(),
                        coberto ? "coberto pelo plano " + Formatos.rotuloPlano(plano) : null));
            }
            renderizar(new ProntuarioView().construir(itens));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    @Override
    public String titulo() {
        return "Prontuário médico";
    }

    @Override
    public String chaveMenu() {
        return "prontuario";
    }
}
