package clinica_medica.ui.controller;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import clinica_medica.model.Consulta;
import clinica_medica.model.Conta;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.enums.SituacaoPagamento;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.util.Formatos;
import clinica_medica.ui.view.ContasView;
import clinica_medica.ui.view.ContasView.LinhaPaga;

/**
 * Contas existem apenas para pacientes sem plano (ContaService). Para quem tem plano, as consultas
 * realizadas são exibidas como "cobertura do plano" (R$ 0,00), apenas na apresentação.
 */
public class ContasController extends ControladorBase {
    private final ContasView view = new ContasView();

    public ContasController(ContextoSistema ctx, Navegador nav) {
        super(ctx, nav);
        atualizar();
    }

    @Override
    public String titulo() {
        return "Contas";
    }

    @Override
    public String chaveMenu() {
        return "contas";
    }

    private void atualizar() {
        try {
            Paciente paciente = ctx.pacienteAutenticado();
            boolean comPlano = paciente.getPlanoSaude() != PlanoSaude.NAO_TENHO;

            List<Conta> pendentes = ctx.contaService.listarPorSituacao(paciente, SituacaoPagamento.PENDENTE).stream()
                    .sorted(Comparator.comparing((Conta c) -> c.getConsulta().getData()).reversed()).toList();

            List<LinhaPaga> pagas = new ArrayList<>();
            BigDecimal totalPago = BigDecimal.ZERO;
            BigDecimal totalPendente = pendentes.stream().map(Conta::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);

            for (Conta c : ctx.contaService.listarPorSituacao(paciente, SituacaoPagamento.PAGA)) {
                totalPago = totalPago.add(c.getValor());
                pagas.add(new LinhaPaga(c.getConsulta().getMedico(), c.getConsulta().getData(), c.getValor(),
                        "Pago em " + Formatos.data(c.getDataPagamento())));
            }
            // Consultas realizadas com plano de saúde: valem o plano registrado no atendimento,
            // e não o plano atual do paciente.
            for (Consulta c : ctx.consultasDoPaciente(paciente)) {
                if (c.getEstado() == EstadoConsulta.REALIZADA
                        && c.getPlanoSaudeAtendimento() != null
                        && c.getPlanoSaudeAtendimento() != PlanoSaude.NAO_TENHO) {
                    pagas.add(new LinhaPaga(c.getMedico(), c.getData(), BigDecimal.ZERO,
                            "Cobertura " + Formatos.rotuloPlano(c.getPlanoSaudeAtendimento())));
                }
            }
            pagas.sort(Comparator.comparing(LinhaPaga::dataConsulta).reversed());

            String aviso = comPlano ? "Seu plano " + Formatos.rotuloPlano(paciente.getPlanoSaude())
                    + " cobre as novas consultas. As realizadas com o plano constam como PAGAS (cobertura)." : null;
            renderizar(view.construir(totalPendente, totalPago, aviso, pendentes, pagas, this::pagar));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    private void pagar(Conta conta) {
        nav.modal(view.modalPagamento(conta, nav::fecharModal, () -> {
            nav.fecharModal();
            try {
                ctx.contaService.pagar(ctx.pacienteAutenticado(), conta);
                sucesso("Pagamento registrado com sucesso! A conta está PAGA.");
            } catch (RuntimeException erro) {
                falha(erro);
            }
            atualizar();
        }));
    }
}
