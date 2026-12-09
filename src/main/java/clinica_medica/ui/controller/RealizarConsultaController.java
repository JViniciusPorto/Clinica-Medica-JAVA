package clinica_medica.ui.controller;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import clinica_medica.model.Consulta;
import clinica_medica.model.Conta;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.RegistroClinico;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Formatos;
import clinica_medica.ui.view.RealizarConsultaView;

/**
 * O médico consulta o histórico (ProntuarioService confere a autorização) e finaliza a consulta pelo
 * ConsultaService, que registra no prontuário e gera a conta quando o paciente não tem plano.
 */
public class RealizarConsultaController extends ControladorBase {
    private final RealizarConsultaView view = new RealizarConsultaView();
    private final Consulta consulta;

    public RealizarConsultaController(ContextoSistema ctx, Navegador nav, Consulta consulta) {
        super(ctx, nav);
        this.consulta = consulta;
        try {
            Medico medico = ctx.medicoAutenticado();
            Paciente paciente = consulta.getPaciente();
            List<RegistroClinico> anteriores = ctx.prontuarioService.consultar(medico, paciente).stream()
                    .sorted(Comparator.comparing(RegistroClinico::getData).reversed()).toList();
            String ultima = anteriores.isEmpty() ? "—" : Formatos.data(anteriores.get(0).getData()) + " · "
                    + especialidadeDe(anteriores.get(0));
            BigDecimal valor = paciente.getPlanoSaude() == PlanoSaude.NAO_TENHO ? consulta.getValorCobrado() : BigDecimal.ZERO;

            renderizar(view.construir(consulta, valor, anteriores.size(), ultima, anteriores, this::especialidadeDe,
                    () -> nav.irConsultasMedico(consulta.getData()), this::finalizar));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    private String especialidadeDe(RegistroClinico registro) {
        Medico m = ctx.buscarMedico(registro.getCpfMedico());
        return m == null ? "—" : Catalogo.rotulo(m.getEspecialidade());
    }

    @Override
    public String titulo() {
        return "Realização da consulta";
    }

    @Override
    public String chaveMenu() {
        return "consultas";
    }

    private void finalizar() {
        if (consulta.getEstado() != EstadoConsulta.AGENDADA) {
            nav.toast(Tipo.ERRO, "Somente consultas AGENDADAS podem ser realizadas.");
            return;
        }
        if (!view.validarPreenchimento()) {
            nav.toast(Tipo.ALERTA, "Preencha todos os campos do atendimento.");
            return;
        }
        try {
            Optional<Conta> conta = ctx.consultaService.realizarConsulta(ctx.medicoAutenticado(),
                    consulta.getPaciente(), consulta.getData(), view.sintomas(), view.diagnostico(),
                    view.tratamento(), view.medicamentos(), view.exames(), view.observacoes());
            sucesso(conta.isPresent()
                    ? "Consulta finalizada e registrada no prontuário. Conta gerada: " + Formatos.moeda(conta.get().getValor()) + "."
                    : "Consulta finalizada e registrada no prontuário.");
            nav.irConsultasMedico(consulta.getData());
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }
}
