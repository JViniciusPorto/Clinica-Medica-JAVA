package clinica_medica.ui.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.Genero;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.core.ResumoMedico;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Formatos;
import clinica_medica.ui.view.InicioMedicoView;

public class InicioMedicoController extends ControladorBase {

    public InicioMedicoController(ContextoSistema ctx, Navegador nav) {
        super(ctx, nav);
        try {
            Medico medico = ctx.medicoAutenticado();
            LocalDate hoje = LocalDate.now();
            List<Consulta> todas = ctx.consultasDoMedico(medico);
            ResumoMedico resumo = ctx.resumo(medico);

            String tratamento = switch (medico.getGenero()) {
                case FEMININO -> "Dra. ";
                case MASCULINO -> "Dr. ";
                case PREFIRO_NAO_DIZER -> "";
            };
            String saudacao = Formatos.saudacao() + ", " + tratamento + Formatos.primeiroNome(medico.getNomeUsuario()) + "!";
            String subtitulo = Catalogo.rotulo(medico.getEspecialidade()) + " · limite de "
                    + medico.getEspecialidade().limiteConsultas() + " atendimentos por dia · Atendimentos de " + Formatos.data(hoje);

            int agendadas = (int) todas.stream()
                    .filter(c -> c.getEstado() == EstadoConsulta.AGENDADA && !c.getData().isBefore(hoje)).count();
            List<Consulta> doDia = todas.stream().filter(c -> c.getData().equals(hoje)).toList();

            // consultas realizadas nos últimos 6 meses (incluindo o atual)
            List<InicioMedicoView.Mes> meses = new ArrayList<>();
            int total = 0;
            for (int i = 5; i >= 0; i--) {
                LocalDate referencia = hoje.minusMonths(i);
                int quantidade = (int) todas.stream().filter(c -> c.getEstado() == EstadoConsulta.REALIZADA
                        && c.getData().getYear() == referencia.getYear()
                        && c.getData().getMonth() == referencia.getMonth()).count();
                total += quantidade;
                meses.add(new InicioMedicoView.Mes(Formatos.mesAbreviado(referencia), quantidade, i == 0));
            }

            var dados = new InicioMedicoView.Dados(saudacao, subtitulo, resumo.consultasRealizadas(), agendadas,
                    ctx.totalNasFilas(medico), resumo.media(), doDia, meses, total);
            renderizar(new InicioMedicoView().construir(dados, c -> nav.irRealizarConsulta(c), () -> nav.irPara("consultas")));
        } catch (RuntimeException erro) {
            falha(erro);
        }
    }

    @Override
    public String titulo() {
        return "Início";
    }

    @Override
    public String chaveMenu() {
        return "inicio";
    }
}
