package clinica_medica.ui.view;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.Especialidade;
import clinica_medica.ui.component.CampoForm;
import clinica_medica.ui.component.CartaoSelecao;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Formatos;

/** Cadastro, etapa 2 (médico): especialidade, planos aceitos e valor-base da consulta particular. */
public class CadastroMedicoView {
    private static final PlanoSaude[] PLANOS = {PlanoSaude.HAPVIDA, PlanoSaude.UNIMED, PlanoSaude.IPM,
            PlanoSaude.SULAMERICA, PlanoSaude.BRADESCO};

    private final ToggleGroup grupoEspecialidade = new ToggleGroup();
    private final Map<PlanoSaude, CheckBox> checks = new EnumMap<>(PlanoSaude.class);
    private final TextField valor = new TextField();
    private final Label valorFinal = Componentes.legenda("");
    private final CampoForm campoEspecialidade;
    private final CampoForm campoValor;
    private final VBox areaErro = new VBox();
    private final Node raiz;

    public CadastroMedicoView(String resumo, Runnable aoEditar, Runnable aoVoltar, Runnable aoFinalizar) {
        GridPane especialidades = new GridPane();
        especialidades.setHgap(12);
        especialidades.setVgap(12);
        ColumnConstraints terco = new ColumnConstraints();
        terco.setPercentWidth(33.3);
        especialidades.getColumnConstraints().addAll(terco, terco, terco);
        int i = 0;
        for (Catalogo.OpcaoEspecialidade opcao : Catalogo.ESPECIALIDADES) {
            CartaoSelecao<Catalogo.OpcaoEspecialidade> cartao =
                    new CartaoSelecao<>(opcao, opcao.rotulo(), null, opcao.icone(), grupoEspecialidade);
            GridPane.setHgrow(cartao, Priority.ALWAYS);
            especialidades.add(cartao, i % 3, i / 3);
            i++;
        }
        campoEspecialidade = new CampoForm("Escolha uma opção", especialidades);

        FlowPane planos = new FlowPane(28, 10);
        for (PlanoSaude plano : PLANOS) {
            CheckBox check = new CheckBox(Formatos.rotuloPlano(plano));
            check.getStyleClass().add("check-plano");
            checks.put(plano, check);
            planos.getChildren().add(check);
        }
        VBox blocoPlanos = new VBox(10, Componentes.secao("Planos de saúde aceitos"),
                Componentes.legenda("Marque todos que se aplicam"), planos);
        blocoPlanos.setSpacing(8);

        grupoEspecialidade.selectedToggleProperty().addListener((o, a, b) -> atualizarPlanosHabilitados());

        valor.setPromptText("0,00");
        valor.getStyleClass().add("campo-valor");
        valor.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("[0-9]*[,.]?[0-9]{0,2}") ? c : null));
        valor.textProperty().addListener((o, a, b) -> atualizarValorFinal());
        Label prefixo = Componentes.rotulo("R$", "prefixo-valor");
        HBox caixaValor = new HBox(8, prefixo, valor);
        caixaValor.setAlignment(Pos.CENTER_LEFT);
        caixaValor.getStyleClass().add("campo-entrada");
        caixaValor.setMaxWidth(260);
        HBox.setHgrow(valor, Priority.ALWAYS);
        valor.getStyleClass().add("campo-interno");
        campoValor = new CampoForm("Valor (R$)", caixaValor);

        VBox blocoValor = new VBox(8, Componentes.secao("Valor-base da consulta particular"), campoValor,
                Componentes.legenda("Cobrado de pacientes sem plano de saúde. Apenas números e vírgula são aceitos."),
                valorFinal);

        HBox faixa = new HBox(10, Componentes.banner(Tipo.SUCESSO, resumo));
        HBox.setHgrow(faixa.getChildren().get(0), Priority.ALWAYS);
        faixa.getChildren().add(Componentes.link("Editar", aoEditar));
        faixa.setAlignment(Pos.CENTER);

        HBox botoes = new HBox(12, Componentes.secundario("Voltar", aoVoltar), Componentes.espaco(),
                Componentes.acaoFinal("Finalizar cadastro", aoFinalizar));
        botoes.setAlignment(Pos.CENTER_LEFT);
        VBox.setMargin(botoes, new Insets(8, 0, 0, 0));

        VBox conteudo = new VBox(16, faixa, Componentes.secao("Especialidade"), campoEspecialidade, blocoPlanos,
                Componentes.banner(Tipo.SUCESSO, "Atendimento particular disponível automaticamente — não é preciso marcar \"Não tenho\"."),
                blocoValor, areaErro, botoes);
        raiz = CadastroLayout.montar(2, conteudo);
        atualizarValorFinal();
    }

    /** Planos que a especialidade não aceita (regra da própria especialidade) ficam desmarcados e desabilitados. */
    private void atualizarPlanosHabilitados() {
        Especialidade especialidade = getEspecialidade();
        for (PlanoSaude plano : PLANOS) {
            CheckBox check = checks.get(plano);
            boolean aceita = especialidade == null || especialidade.aceitaPlano(plano);
            check.setDisable(!aceita);
            if (!aceita) check.setSelected(false);
        }
        atualizarValorFinal();
    }

    private void atualizarValorFinal() {
        Especialidade especialidade = getEspecialidade();
        BigDecimal base = getValorBase();
        if (especialidade == null || base == null || base.signum() <= 0) {
            valorFinal.setText("");
            return;
        }
        valorFinal.setText("Valor cobrado do paciente particular em " + Catalogo.rotulo(especialidade).toLowerCase()
                + ": " + Formatos.moeda(especialidade.valorConsulta(base)) + " (a especialidade pode ajustar o valor-base).");
    }

    public Especialidade getEspecialidade() {
        if (grupoEspecialidade.getSelectedToggle() == null) return null;
        @SuppressWarnings("unchecked")
        CartaoSelecao<Catalogo.OpcaoEspecialidade> cartao =
                (CartaoSelecao<Catalogo.OpcaoEspecialidade>) grupoEspecialidade.getSelectedToggle();
        return cartao.getValor().criar();
    }

    public Set<PlanoSaude> getPlanosSelecionados() {
        Set<PlanoSaude> selecionados = new HashSet<>();
        checks.forEach((plano, check) -> {
            if (check.isSelected()) selecionados.add(plano);
        });
        return selecionados;
    }

    /** null quando o texto não é um número válido. */
    public BigDecimal getValorBase() {
        try {
            return Formatos.lerValor(valor.getText());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public CampoForm campoEspecialidade() { return campoEspecialidade; }
    public CampoForm campoValor() { return campoValor; }

    public void mostrarErroGeral(String mensagem) {
        areaErro.getChildren().setAll(Componentes.banner(Tipo.ERRO, mensagem));
    }

    public void limparErros() {
        areaErro.getChildren().clear();
        campoEspecialidade.limparErro();
        campoValor.limparErro();
    }

    public Node raiz() {
        return raiz;
    }
}
