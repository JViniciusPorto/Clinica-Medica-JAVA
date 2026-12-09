package clinica_medica.ui.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import clinica_medica.model.Consulta;
import clinica_medica.model.ListaEspera;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.util.Formatos;
import clinica_medica.ui.view.AgendarConsultaView;
import clinica_medica.ui.view.AgendarConsultaView.Estado;
import clinica_medica.ui.view.AgendarConsultaView.Situacao;

/**
 * Agendamento: a interface só mostra o que a regra de negócio decide. A disponibilidade é calculada
 * a partir do limite da especialidade; quem agenda (ou entra na fila) é sempre o ConsultaService.
 */
public class AgendarConsultaController extends ControladorBase {
    private final AgendarConsultaView view = new AgendarConsultaView();

    public AgendarConsultaController(ContextoSistema ctx, Navegador nav, Medico preSelecionado) {
        super(ctx, nav);
        try {
            List<Medico> medicos = ctx.medicosVisiveis(null, null);
            renderizar(view.construir(medicos, preSelecionado, () -> atualizarResumo(null)));
            atualizarResumo(null);
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    @Override
    public String titulo() {
        return "Agendar consulta";
    }

    @Override
    public String chaveMenu() {
        return "agendar";
    }

    private void atualizarResumo(String sucesso) {
        Medico medico = view.medicoSelecionado();
        LocalDate data = view.dataSelecionada();
        if (medico == null || data == null) {
            view.mostrarEstado(null, null, null, null);
            return;
        }
        view.mostrarEstado(calcularEstado(medico, data), this::confirmar, this::confirmar, sucesso);
    }

    private Estado calcularEstado(Medico medico, LocalDate data) {
        Paciente paciente = ctx.pacienteAutenticado();
        String plano = paciente.getPlanoSaude() == PlanoSaude.NAO_TENHO
                ? "Particular — " + Formatos.moeda(medico.calcularValorConsulta())
                : Formatos.rotuloPlano(paciente.getPlanoSaude()) + " — sem custo para você";

        int limite = medico.getEspecialidade().limiteConsultas();
        int ocupadas = ctx.agendadasNoDia(medico, data).size();
        ListaEspera fila = ctx.filaDe(medico, data);

        // restrições que o ConsultaService também aplicaria: mostramos antes de o usuário tentar
        String bloqueio = null;
        try {
            medico.getEspecialidade().validarPaciente(paciente);
            if (!medico.aceitaPlano(paciente.getPlanoSaude())) {
                bloqueio = "Este médico não atende o plano de saúde do paciente!";
            } else if (ctx.consultaRepositorio.existe(medico.getCPF(), paciente.getCPF(), data)) {
                bloqueio = "Você já possui uma consulta com este médico nesta data.";
            } else if (fila != null && fila.contemPaciente(paciente)) {
                bloqueio = "Você já está na lista de espera deste médico para esta data.";
            }
        } catch (IllegalArgumentException erro) {
            bloqueio = erro.getMessage();
        }
        if (bloqueio != null) {
            return new Estado(medico, data, plano, Situacao.BLOQUEADO, ocupadas, limite, 0, bloqueio);
        }

        int naFila = fila == null ? 0 : fila.tamanho();
        if (ocupadas >= limite) {
            return new Estado(medico, data, plano, Situacao.LOTADA, ocupadas, limite, naFila + 1, null);
        }
        if (naFila > 0) {
            return new Estado(medico, data, plano, Situacao.FILA, ocupadas, limite, naFila + 1, null);
        }
        return new Estado(medico, data, plano, Situacao.VAGA, ocupadas, limite, 0, null);
    }

    private void confirmar() {
        Medico medico = view.medicoSelecionado();
        LocalDate data = view.dataSelecionada();
        try {
            Optional<Consulta> consulta = ctx.consultaService.agendar(medico, ctx.pacienteAutenticado(), data);
            String mensagem = consulta.isPresent()
                    ? "Consulta agendada com sucesso! Ela aparece em \"Minhas consultas > Agendadas\"."
                    : "Você entrou na lista de espera. Acompanhe em \"Minhas consultas > Em lista de espera\".";
            sucesso(consulta.isPresent() ? "Consulta agendada com sucesso!" : "Você entrou na lista de espera.");
            atualizarResumo(mensagem);
        } catch (RuntimeException erro) {
            atualizarResumo(null);
            falha(erro);
        }
    }
}
