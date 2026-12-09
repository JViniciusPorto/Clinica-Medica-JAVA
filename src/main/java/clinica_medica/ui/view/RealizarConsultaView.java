package clinica_medica.ui.view;

import java.math.BigDecimal;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import clinica_medica.model.Consulta;
import clinica_medica.model.Paciente;
import clinica_medica.model.RegistroClinico;
import clinica_medica.ui.component.CampoForm;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Icones;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.util.Cores;
import clinica_medica.ui.util.Formatos;

/** Tela principal do médico: dados do paciente e prontuário anterior à esquerda, formulário à direita. */
public class RealizarConsultaView {
    private final TextArea sintomas = area();
    private final TextArea diagnostico = area();
    private final TextArea tratamento = area();
    private final TextArea medicamentos = area();
    private final TextArea exames = area();
    private final TextArea observacoes = area();
    private final CampoForm cSintomas = new CampoForm("Sintomas", sintomas);
    private final CampoForm cDiagnostico = new CampoForm("Diagnóstico", diagnostico);
    private final CampoForm cTratamento = new CampoForm("Tratamento sugerido", tratamento);
    private final CampoForm cMedicamentos = new CampoForm("Medicamentos", medicamentos);
    private final CampoForm cExames = new CampoForm("Exames solicitados", exames);
    private final CampoForm cObservacoes = new CampoForm("Observações gerais", observacoes);

    private static TextArea area() {
        TextArea a = new TextArea();
        a.setWrapText(true);
        a.setPrefRowCount(5);
        a.setPromptText("Descreva aqui...");
        return a;
    }

    public Node construir(Consulta consulta, BigDecimal valorExibido, int consultasNaClinica, String ultimaConsulta,
                          List<RegistroClinico> anteriores, java.util.function.Function<RegistroClinico, String> especialidadeDe,
                          Runnable aoVoltar, Runnable aoFinalizar) {
        Paciente p = consulta.getPaciente();

        // ---------- esquerda ----------
        VBox dados = new VBox(10,
                linhaDado("IDADE", p.calcularIdade() + " anos"),
                linhaDado("PLANO DE SAÚDE", Formatos.planoDoUsuario(p.getPlanoSaude()).replace("Sem plano", "Particular")),
                linhaDado("CONSULTAS NA CLÍNICA", consultasNaClinica + " realizadas"),
                linhaDado("ÚLTIMA CONSULTA", ultimaConsulta));
        HBox topoPaciente = new HBox(14, Componentes.avatar(p.getCPF(), 72),
                new VBox(2, Componentes.rotulo(p.getNomeUsuario(), "perfil-nome"), Componentes.legenda("Paciente")));
        topoPaciente.setAlignment(Pos.CENTER_LEFT);
        VBox cartaoPaciente = Componentes.card(topoPaciente, dados);

        VBox historico = new VBox(10);
        HBox tituloHist = new HBox(8, Icones.criar(Icone.CADEADO, 16, Cores.PRIMARIA),
                Componentes.rotulo("Prontuário anterior", "titulo-card"));
        tituloHist.setAlignment(Pos.CENTER_LEFT);
        historico.getChildren().add(tituloHist);
        if (anteriores.isEmpty()) historico.getChildren().add(Componentes.legenda("Nenhuma consulta anterior registrada."));
        for (RegistroClinico r : anteriores) {
            VBox item = new VBox(3, Componentes.rotulo(Formatos.data(r.getData()), "prontuario-data"),
                    Componentes.rotulo(r.getNomeMedico() + " · " + especialidadeDe.apply(r), "medico-nome"),
                    Componentes.corpoQuebrado(semPontoFinal(r.getDiagnostico()) + " · " + semPontoFinal(r.getMedicamentos()) + " · Exames: " + semPontoFinal(r.getExames()), "legenda"));
            item.getStyleClass().add("secao-clinica");
            item.setPadding(new Insets(10));
            historico.getChildren().add(item);
        }
        VBox cartaoHistorico = Componentes.card(historico);

        VBox esquerda = new VBox(16, cartaoPaciente, cartaoHistorico);
        esquerda.setPrefWidth(330);
        esquerda.setMinWidth(330);
        esquerda.setMaxWidth(330);

        // ---------- direita ----------
        boolean comPlano = p.getPlanoSaude() != clinica_medica.model.enums.PlanoSaude.NAO_TENHO;
        HBox resumo = new HBox(34,
                par("MÉDICO", Formatos.tituloMedico(consulta.getMedico())), par("PACIENTE", p.getNomeUsuario()),
                par("DATA DA CONSULTA", Formatos.data(consulta.getData())), par("VALOR COBRADO", Formatos.moeda(valorExibido)));
        Label aviso = Componentes.rotulo(comPlano
                ? "Plano " + Formatos.rotuloPlano(p.getPlanoSaude()) + ": sem cobrança ao paciente"
                : "Particular: ao finalizar, será gerada uma conta de " + Formatos.moeda(valorExibido),
                "texto-sucesso");
        HBox estado = new HBox(14, Componentes.badgeEstado(consulta.getEstado()), aviso);
        estado.setAlignment(Pos.CENTER_LEFT);
        VBox cartaoResumo = Componentes.card(resumo, estado);

        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(14);
        ColumnConstraints metade = new ColumnConstraints();
        metade.setPercentWidth(50);
        form.getColumnConstraints().addAll(metade, metade);
        form.add(cSintomas, 0, 0);
        form.add(cDiagnostico, 1, 0);
        form.add(cTratamento, 0, 1);
        form.add(cMedicamentos, 1, 1);
        form.add(cExames, 0, 2);
        form.add(cObservacoes, 1, 2);

        HBox botoes = new HBox(12, Componentes.secundario("Voltar à lista", aoVoltar), Componentes.espaco(),
                Componentes.acaoFinal("Finalizar consulta", aoFinalizar));
        botoes.setAlignment(Pos.CENTER_LEFT);

        VBox direita = new VBox(16, cartaoResumo, form,
                Componentes.banner(Tipo.INFO, "Todos os campos são obrigatórios — escreva \"Nenhum\" quando não se aplicar. "
                        + "Após finalizar, a consulta passa a REALIZADA e integra o prontuário."), botoes);
        HBox.setHgrow(direita, Priority.ALWAYS);

        HBox tela = new HBox(20, esquerda, direita);
        tela.setAlignment(Pos.TOP_LEFT);
        return tela;
    }

    private static String semPontoFinal(String texto) {
        String t = texto == null ? "" : texto.trim();
        return t.endsWith(".") ? t.substring(0, t.length() - 1) : t;
    }

    private Node linhaDado(String rotulo, String valor) {
        HBox linha = new HBox(Componentes.rotulo(rotulo, "dado-rotulo"), Componentes.espaco(), Componentes.rotulo(valor, "resumo-valor"));
        linha.setAlignment(Pos.CENTER_LEFT);
        linha.getStyleClass().add("dado-caixa");
        linha.setPadding(new Insets(0, 0, 8, 0));
        return linha;
    }

    private Node par(String rotulo, String valor) {
        return new VBox(3, Componentes.rotulo(rotulo, "dado-rotulo"), Componentes.rotulo(valor, "resumo-valor"));
    }

    // ---------- leitura/validação ----------

    public String sintomas() { return sintomas.getText(); }
    public String diagnostico() { return diagnostico.getText(); }
    public String tratamento() { return tratamento.getText(); }
    public String medicamentos() { return medicamentos.getText(); }
    public String exames() { return exames.getText(); }
    public String observacoes() { return observacoes.getText(); }

    /** Marca como erro os campos vazios; devolve true quando todos estão preenchidos. */
    public boolean validarPreenchimento() {
        boolean ok = true;
        CampoForm[] campos = {cSintomas, cDiagnostico, cTratamento, cMedicamentos, cExames, cObservacoes};
        TextArea[] areas = {sintomas, diagnostico, tratamento, medicamentos, exames, observacoes};
        for (int i = 0; i < campos.length; i++) {
            campos[i].limparErro();
            if (areas[i].getText() == null || areas[i].getText().isBlank()) {
                campos[i].mostrarErro("Preencha este campo (use \"Nenhum\" se não se aplicar).");
                ok = false;
            }
        }
        return ok;
    }
}
