package clinica_medica.ui.view;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.Period;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.component.CampoForm;
import clinica_medica.ui.component.CartaoSelecao;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.util.Formatos;

/** Cadastro, etapa 2 (paciente): data de nascimento (idade calculada) e plano de saúde. */
public class CadastroPacienteView {
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final DatePicker data = new DatePicker();
    private final CampoForm campoData = new CampoForm("Data de nascimento", data);
    private final Label idade = Componentes.rotulo("Idade: calculada após informar uma data válida", "campo-desabilitado");
    private final ToggleGroup grupoPlano = new ToggleGroup();
    private final CampoForm campoPlano;
    private final VBox areaErro = new VBox();
    private final Node raiz;

    public CadastroPacienteView(String resumo, Runnable aoEditar, Runnable aoVoltar, Runnable aoFinalizar) {
        data.setPromptText("dd/mm/aaaa");
        data.setEditable(true);
        data.setMaxWidth(Double.MAX_VALUE);
        data.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate valor) {
                return valor == null ? "" : valor.format(FORMATO);
            }

            @Override
            public LocalDate fromString(String texto) {
                return interpretar(texto);
            }
        });
        data.getEditor().textProperty().addListener((o, a, novo) -> atualizarIdade());
        data.valueProperty().addListener((o, a, novo) -> atualizarIdade());
        // desabilita datas futuras no calendário
        data.setDayCellFactory(picker -> new javafx.scene.control.DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean vazio) {
                super.updateItem(item, vazio);
                setDisable(!vazio && item.isAfter(LocalDate.now()));
            }
        });

        idade.setMaxWidth(Double.MAX_VALUE);
        idade.getStyleClass().add("campo-informativo");
        CampoForm campoIdade = new CampoForm("Idade (automática)", idade);

        GridPane datas = new GridPane();
        datas.setHgap(16);
        ColumnConstraints metade = new ColumnConstraints();
        metade.setPercentWidth(50);
        datas.getColumnConstraints().addAll(metade, metade);
        datas.add(campoData, 0, 0);
        datas.add(campoIdade, 1, 0);

        GridPane planos = new GridPane();
        planos.setHgap(12);
        planos.setVgap(12);
        ColumnConstraints terco = new ColumnConstraints();
        terco.setPercentWidth(33.3);
        planos.getColumnConstraints().addAll(terco, terco, terco);
        PlanoSaude[] ordem = {PlanoSaude.NAO_TENHO, PlanoSaude.HAPVIDA, PlanoSaude.UNIMED,
                PlanoSaude.IPM, PlanoSaude.SULAMERICA, PlanoSaude.BRADESCO};
        for (int i = 0; i < ordem.length; i++) {
            PlanoSaude plano = ordem[i];
            CartaoSelecao<PlanoSaude> cartao = new CartaoSelecao<>(plano, Formatos.rotuloPlano(plano),
                    plano == PlanoSaude.NAO_TENHO ? "Atendimento particular" : "Plano de saúde", null, grupoPlano);
            cartao.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(cartao, Priority.ALWAYS);
            planos.add(cartao, i % 3, i / 3);
        }
        campoPlano = new CampoForm("Plano de saúde (selecione somente um)", planos);

        Label chipResumo = Componentes.rotulo(resumo, "resumo-texto");
        HBox faixa = new HBox(10, Componentes.banner(Tipo.SUCESSO, resumo));
        HBox.setHgrow(faixa.getChildren().get(0), Priority.ALWAYS);
        faixa.getChildren().add(Componentes.link("Editar", aoEditar));
        faixa.setAlignment(Pos.CENTER);
        faixa.getStyleClass().add("faixa-resumo");

        HBox botoes = new HBox(12, Componentes.secundario("Voltar", aoVoltar), Componentes.espaco(),
                Componentes.acaoFinal("Finalizar cadastro", aoFinalizar));
        botoes.setAlignment(Pos.CENTER_LEFT);

        VBox conteudo = new VBox(16, faixa, Componentes.secao("Dados do paciente"), datas, campoPlano,
                Componentes.banner(Tipo.INFO, "A idade não é digitada: ela é calculada automaticamente a partir da data de nascimento."),
                areaErro, botoes);
        VBox.setMargin(botoes, new Insets(8, 0, 0, 0));
        raiz = CadastroLayout.montar(2, conteudo);
    }

    private LocalDate interpretar(String texto) {
        if (texto == null || texto.isBlank()) return null;
        try {
            return LocalDate.parse(texto.trim(), FORMATO);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Lê o que foi digitado (ou escolhido no calendário); null quando inválido ou vazio. */
    public LocalDate getDataNascimento() {
        String texto = data.getEditor().getText();
        return interpretar(texto);
    }

    public boolean dataPreenchida() {
        String texto = data.getEditor().getText();
        return texto != null && !texto.isBlank();
    }

    private void atualizarIdade() {
        LocalDate nascimento = getDataNascimento();
        if (nascimento == null || nascimento.isAfter(LocalDate.now())) {
            idade.setText("Idade: calculada após informar uma data válida");
        } else {
            idade.setText("Idade: " + Period.between(nascimento, LocalDate.now()).getYears() + " anos");
        }
    }

    @SuppressWarnings("unchecked")
    public PlanoSaude getPlano() {
        return grupoPlano.getSelectedToggle() == null ? null
                : ((CartaoSelecao<PlanoSaude>) grupoPlano.getSelectedToggle()).getValor();
    }

    public CampoForm campoData() { return campoData; }
    public CampoForm campoPlano() { return campoPlano; }

    public void mostrarErroGeral(String mensagem) {
        areaErro.getChildren().setAll(Componentes.banner(Tipo.ERRO, mensagem));
    }

    public void limparErros() {
        areaErro.getChildren().clear();
        campoData.limparErro();
        campoPlano.limparErro();
    }

    public Node raiz() {
        return raiz;
    }
}
