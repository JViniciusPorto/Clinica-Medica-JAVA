package clinica_medica.ui.controller;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.core.ResumoMedico;
import clinica_medica.ui.util.Formatos;
import clinica_medica.ui.view.InicioPacienteView;

public class InicioPacienteController extends ControladorBase {

    public InicioPacienteController(ContextoSistema ctx, Navegador nav) {
        super(ctx, nav);
        atualizar();
    }

    @Override
    public String titulo() {
        return "Início";
    }

    @Override
    public String chaveMenu() {
        return "inicio";
    }

    private void atualizar() {
        try {
            Paciente paciente = ctx.pacienteAutenticado();
            LocalDate hoje = LocalDate.now();

            String filtro = paciente.getPlanoSaude() == PlanoSaude.NAO_TENHO
                    ? "Atendimento particular: exibindo todos os médicos"
                    : "Exibindo apenas médicos que aceitam o plano " + Formatos.rotuloPlano(paciente.getPlanoSaude());

            List<Consulta> proximas = ctx.consultasDoPaciente(paciente).stream()
                    .filter(c -> c.getEstado() == EstadoConsulta.AGENDADA && !c.getData().isBefore(hoje))
                    .sorted(Comparator.comparing(Consulta::getData)).toList();

            List<ResumoMedico> melhores = ctx.medicosVisiveis(null, null).stream()
                    .map(ctx::resumo)
                    .sorted(Comparator.comparingDouble(ResumoMedico::media).reversed()
                            .thenComparing(Comparator.comparingInt(ResumoMedico::totalAvaliacoes).reversed()))
                    .limit(3).toList();

            var dados = new InicioPacienteView.Dados(Formatos.primeiroNome(paciente.getNomeUsuario()), hoje, filtro,
                    ctx.estatisticasService.calcularTotalConsultasRealizadas(),
                    ctx.estatisticasService.calcularMediaGeralAvaliacoes(),
                    proximas.size(), melhores, proximas.stream().limit(2).toList());

            renderizar(new InicioPacienteView().construir(dados,
                    texto -> nav.irBuscarMedicos(texto, null),
                    opcao -> nav.irBuscarMedicos("", opcao),
                    () -> nav.irBuscarMedicos("", null),
                    resumo -> nav.irPerfilMedico(resumo.medico()),
                    resumo -> nav.irAgendar(resumo.medico()),
                    () -> nav.irMinhasConsultas(0)));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }
}
