package clinica_medica.ui.controller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import clinica_medica.model.Consulta;
import clinica_medica.model.ListaEspera;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.view.MinhasConsultasView;
import clinica_medica.ui.view.MinhasConsultasView.CardAgendada;
import clinica_medica.ui.view.MinhasConsultasView.CardEspera;
import clinica_medica.ui.view.MinhasConsultasView.CardRealizada;

public class MinhasConsultasController extends ControladorBase {
    private final MinhasConsultasView view = new MinhasConsultasView();
    private int aba;

    public MinhasConsultasController(ContextoSistema ctx, Navegador nav) {
        this(ctx, nav, 0);
    }

    public MinhasConsultasController(ContextoSistema ctx, Navegador nav, int abaInicial) {
        super(ctx, nav);
        this.aba = abaInicial;
        atualizar();
    }

    @Override
    public String titulo() {
        return "Minhas consultas";
    }

    @Override
    public String chaveMenu() {
        return "consultas";
    }

    private void atualizar() {
        try {
            Paciente paciente = ctx.pacienteAutenticado();
            List<Consulta> todas = ctx.consultasDoPaciente(paciente);

            List<CardAgendada> agendadas = new ArrayList<>();
            for (Consulta c : todas.stream().filter(x -> x.getEstado() == EstadoConsulta.AGENDADA)
                    .sorted(Comparator.comparing(Consulta::getData)).toList()) {
                agendadas.add(new CardAgendada(c, posicaoNoDia(c)));
            }

            List<CardEspera> espera = new ArrayList<>();
            for (ListaEspera fila : ctx.filasDoPaciente(paciente)) {
                int posicao = 1;
                for (Paciente p : fila.getPacientes()) {
                    if (p.getCPF().equals(paciente.getCPF())) break;
                    posicao++;
                }
                espera.add(new CardEspera(fila, posicao));
            }

            List<CardRealizada> realizadas = todas.stream()
                    .filter(x -> x.getEstado() == EstadoConsulta.REALIZADA)
                    .sorted(Comparator.comparing(Consulta::getData).reversed())
                    .map(c -> new CardRealizada(c, ctx.valorDevido(paciente, c), ctx.planoDoAtendimento(paciente, c) != PlanoSaude.NAO_TENHO))
                    .toList();

            List<Consulta> canceladas = todas.stream().filter(x -> x.getEstado() == EstadoConsulta.CANCELADA)
                    .sorted(Comparator.comparing(Consulta::getData).reversed()).toList();

            var dados = new MinhasConsultasView.Dados(agendadas, espera, realizadas, canceladas);
            renderizar(view.construir(dados, aba, new MinhasConsultasView.Acoes(
                    indice -> { aba = indice; atualizar(); },
                    this::pedirCancelamento, c -> detalhes(c, paciente), this::avaliar)));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    /** Ordem de atendimento no dia: ordem de agendamento entre as consultas AGENDADAS do médico na data. */
    private int posicaoNoDia(Consulta consulta) {
        List<Consulta> doDia = ctx.agendadasNoDia(consulta.getMedico(), consulta.getData());
        for (int i = 0; i < doDia.size(); i++) {
            if (doDia.get(i).getPaciente().getCPF().equals(consulta.getPaciente().getCPF())) return i + 1;
        }
        return doDia.size() + 1;
    }

    private void pedirCancelamento(Consulta consulta) {
        nav.modal(view.modalCancelar(nav::fecharModal, () -> {
            nav.fecharModal();
            try {
                Optional<Consulta> promovida = ctx.consultaService.cancelar(
                        consulta.getMedico(), ctx.pacienteAutenticado(), consulta.getData());
                sucesso(promovida.isPresent()
                        ? "Consulta cancelada. A vaga foi liberada e o primeiro da lista de espera foi promovido."
                        : "Consulta cancelada. A vaga foi liberada.");
            } catch (RuntimeException erro) {
                falha(erro);
            }
            atualizar();
            nav.atualizarSino();
        }));
    }

    private void detalhes(Consulta consulta, Paciente paciente) {
        nav.modal(view.modalDetalhes(consulta, ctx.valorDevido(paciente, consulta),
                ctx.planoDoAtendimento(paciente, consulta) != PlanoSaude.NAO_TENHO, nav::fecharModal));
    }

    private void avaliar(Consulta consulta) {
        nav.modal(view.modalAvaliar(consulta, (nota, texto) -> {
            try {
                ctx.avaliacaoService.registrarAvaliacao(consulta.getMedico().getCPF(), consulta.getData(), texto, nota);
            } catch (RuntimeException erro) {
                return ControladorBase.mensagemDe(erro);
            }
            nav.fecharModal();
            sucesso("Avaliação enviada. Obrigado pelo seu comentário!");
            atualizar();
            return null;
        }, nav::fecharModal));
    }
}
