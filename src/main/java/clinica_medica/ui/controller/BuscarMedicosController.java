package clinica_medica.ui.controller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.core.ResumoMedico;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Formatos;
import clinica_medica.ui.view.BuscarMedicosView;

/**
 * Pesquisa por nome ou especialidade. O filtro de plano é feito pelo EstatisticasService
 * (pacientes sem plano veem todos os médicos); aqui só combinamos nome e especialidade.
 */
public class BuscarMedicosController extends ControladorBase {
    private String texto;
    private Catalogo.OpcaoEspecialidade filtro;
    private BuscarMedicosView view = new BuscarMedicosView();

    public BuscarMedicosController(ContextoSistema ctx, Navegador nav, String texto, Catalogo.OpcaoEspecialidade filtro) {
        super(ctx, nav);
        this.texto = texto == null ? "" : texto;
        this.filtro = filtro;
        atualizar();
    }

    @Override
    public String titulo() {
        return "Buscar médicos";
    }

    @Override
    public String chaveMenu() {
        return "buscar";
    }

    private void buscar() {
        texto = view.texto();
        atualizar();
    }

    private void atualizar() {
        try {
            Paciente paciente = ctx.pacienteAutenticado();
            List<Medico> encontrados = pesquisar();
            List<ResumoMedico> resultados = encontrados.stream().map(ctx::resumo)
                    .sorted(Comparator.comparingDouble(ResumoMedico::media).reversed()).toList();

            String quantidade = resultados.size() + (resultados.size() == 1 ? " resultado" : " resultados");
            String mensagem = paciente.getPlanoSaude() == PlanoSaude.NAO_TENHO
                    ? "Você não possui plano: exibindo todos os médicos (consulta particular) — " + quantidade + "."
                    : "Filtro ativo: exibindo apenas médicos que aceitam o seu plano ("
                    + Formatos.rotuloPlano(paciente.getPlanoSaude()) + ") — " + quantidade
                    + ". Pacientes sem plano veem todos os médicos.";

            view = new BuscarMedicosView();
            renderizar(view.construir(texto, filtro, mensagem, resultados, paciente, this::buscar,
                    opcao -> {
                        texto = view.texto();
                        filtro = opcao;
                        atualizar();
                    },
                    r -> nav.irPerfilMedico(r.medico()), r -> nav.irAgendar(r.medico())));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    /** Nome (via service) OU especialidade pelo texto digitado, respeitando o chip de especialidade. */
    private List<Medico> pesquisar() {
        var especialidade = filtro == null ? null : filtro.criar();
        String termo = Formatos.semAcento(texto);
        if (termo.isEmpty()) return ctx.medicosVisiveis(null, especialidade);

        Map<String, Medico> uniao = new LinkedHashMap<>();
        for (Medico m : ctx.medicosVisiveis(texto, especialidade)) uniao.put(m.getCPF(), m);
        for (Medico m : ctx.medicosVisiveis(null, especialidade)) {
            if (Formatos.semAcento(Catalogo.rotulo(m.getEspecialidade())).contains(termo)) uniao.putIfAbsent(m.getCPF(), m);
        }
        return new ArrayList<>(uniao.values());
    }
}
