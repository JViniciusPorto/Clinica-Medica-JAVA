package clinica_medica.ui.view;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.Usuario;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.component.CampoForm;
import clinica_medica.ui.component.CampoTexto;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Datas;
import clinica_medica.ui.util.Formatos;

/** Visualização e edição dos próprios dados (paciente ou médico). O CPF identifica o usuário e não é editável. */
public class MeusDadosView {
    private final CampoTexto nome = new CampoTexto(null, "Nome completo");
    private final CampoTexto email = new CampoTexto(null, "E-mail");
    private final CampoTexto cpf = new CampoTexto(null, "CPF");
    private final CampoTexto telefone = new CampoTexto(null, "(85) 98888-1234");
    private final ComboBox<Genero> genero = new ComboBox<>();
    private final DatePicker nascimento = new DatePicker();
    private final ComboBox<PlanoSaude> plano = new ComboBox<>();
    private final Map<PlanoSaude, CheckBox> planos = new EnumMap<>(PlanoSaude.class);

    private final CampoForm campoNome = new CampoForm("Nome completo", nome);
    private final CampoForm campoEmail = new CampoForm("E-mail", email);
    private final CampoForm campoTelefone = new CampoForm("Telefone", telefone);
    private final CampoForm campoGenero = new CampoForm("Gênero", genero);
    private final CampoForm campoNascimento = new CampoForm("Data de nascimento", nascimento);
    private final VBox areaErro = new VBox();

    // ---------- leitura ----------

    public Node construirLeitura(Usuario u, Runnable aoAlterar) {
        VBox card = cabecalho(u, Componentes.primario("Alterar dados", Icone.USUARIO, aoAlterar), null);
        card.getChildren().addAll(Componentes.secao("Dados pessoais"), grade(
                valor("NOME COMPLETO", u.getNomeUsuario()), valor("E-MAIL", u.getEmail()),
                valor("CPF", Formatos.cpf(u.getCPF())), valor("TELEFONE", Formatos.telefone(u.getTelefone())),
                valor("GÊNERO", Formatos.rotuloGenero(u.getGenero()))));

        if (u instanceof Paciente p) {
            card.getChildren().addAll(Componentes.secao("Dados do paciente"), grade(
                    valor("DATA DE NASCIMENTO", Formatos.data(p.getDataNascimento()) + " · " + p.calcularIdade() + " anos"),
                    valor("PLANO DE SAÚDE", Formatos.planoDoUsuario(p.getPlanoSaude()))));
        } else if (u instanceof Medico m) {
            FlowPane chips = new FlowPane(8, 8);
            m.getPlanosAceitos().stream().filter(x -> x != PlanoSaude.NAO_TENHO).sorted()
                    .forEach(x -> chips.getChildren().add(Componentes.chip(Formatos.rotuloPlano(x), true)));
            chips.getChildren().add(Componentes.chip("Particular (sempre)", false));
            VBox planosBox = new VBox(6, Componentes.rotulo("PLANOS DE SAÚDE ACEITOS", "dado-rotulo"), chips);
            card.getChildren().addAll(Componentes.secao("Dados profissionais"), grade(
                    valor("ESPECIALIDADE", Catalogo.rotulo(m.getEspecialidade())),
                    valor("VALOR-BASE DA CONSULTA PARTICULAR", Formatos.moeda(m.getValorBase()))), planosBox);
        }
        card.getChildren().add(Componentes.legenda("Você só pode visualizar e alterar os seus próprios dados."));
        return card;
    }

    private VBox cabecalho(Usuario u, Node acao, String selo) {
        String papel = u instanceof Medico m ? "Médico(a) · " + Catalogo.rotulo(m.getEspecialidade()) : "Paciente";
        VBox nomes = new VBox(3, Componentes.rotulo(u.getNomeUsuario(), "perfil-nome"),
                Componentes.rotulo(papel, "medico-especialidade"));
        nomes.setAlignment(Pos.CENTER_LEFT);
        HBox topo = new HBox(16, Componentes.avatar(u.getCPF(), 72), nomes, Componentes.espaco());
        if (acao != null) topo.getChildren().add(acao);
        if (selo != null) topo.getChildren().add(Componentes.rotulo(selo, "selo-edicao"));
        topo.setAlignment(Pos.CENTER_LEFT);
        VBox card = Componentes.card(topo);
        card.setSpacing(18);
        card.setPadding(new Insets(24));
        return card;
    }

    private Node grade(Node... celulas) {
        GridPane g = new GridPane();
        g.setHgap(40);
        g.setVgap(18);
        ColumnConstraints metade = new ColumnConstraints();
        metade.setPercentWidth(50);
        g.getColumnConstraints().addAll(metade, metade);
        for (int i = 0; i < celulas.length; i++) g.add(celulas[i], i % 2, i / 2);
        return g;
    }

    private Node valor(String rotulo, String valor) {
        VBox caixa = new VBox(4, Componentes.rotulo(rotulo, "dado-rotulo"), Componentes.rotulo(valor, "dado-valor"));
        caixa.getStyleClass().add("dado-caixa");
        caixa.setPadding(new Insets(0, 0, 8, 0));
        return caixa;
    }

    // ---------- edição ----------

    public Node construirEdicao(Usuario u, Runnable aoSalvar, Runnable aoCancelar) {
        nome.setTexto(u.getNomeUsuario());
        email.setTexto(u.getEmail());
        cpf.setTexto(Formatos.cpf(u.getCPF()));
        cpf.setDesabilitado(true);
        telefone.setTexto(Formatos.telefone(u.getTelefone()));
        genero.getItems().setAll(Genero.values());
        genero.setValue(u.getGenero());
        genero.setMaxWidth(Double.MAX_VALUE);
        genero.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Genero g) { return g == null ? "" : Formatos.rotuloGenero(g); }
            @Override public Genero fromString(String s) { return null; }
        });

        VBox card = cabecalho(u, null, "Modo de edição");
        card.getChildren().addAll(Componentes.secao("Dados pessoais"), grade(
                campoNome, campoEmail, new CampoForm("CPF (não pode ser alterado)", cpf), campoTelefone, campoGenero));

        if (u instanceof Paciente p) {
            nascimento.setConverter(Datas.conversor());
            nascimento.setEditable(true);
            nascimento.setValue(p.getDataNascimento());
            nascimento.setMaxWidth(Double.MAX_VALUE);
            nascimento.setDayCellFactory(x -> new DateCell() {
                @Override public void updateItem(LocalDate item, boolean vazio) {
                    super.updateItem(item, vazio);
                    setDisable(!vazio && item.isAfter(LocalDate.now()));
                }
            });
            plano.getItems().setAll(PlanoSaude.values());
            plano.setValue(p.getPlanoSaude());
            plano.setMaxWidth(Double.MAX_VALUE);
            plano.setConverter(new javafx.util.StringConverter<>() {
                @Override public String toString(PlanoSaude x) { return x == null ? "" : Formatos.planoDoUsuario(x); }
                @Override public PlanoSaude fromString(String s) { return null; }
            });
            card.getChildren().addAll(Componentes.secao("Dados do paciente"),
                    grade(campoNascimento, new CampoForm("Plano de saúde", plano)));
        } else if (u instanceof Medico m) {
            CampoTexto especialidade = new CampoTexto(null, "");
            especialidade.setTexto(Catalogo.rotulo(m.getEspecialidade()));
            especialidade.setDesabilitado(true);
            CampoTexto valorBase = new CampoTexto(null, "");
            valorBase.setTexto(Formatos.moeda(m.getValorBase()));
            valorBase.setDesabilitado(true);

            FlowPane checks = new FlowPane(28, 10);
            for (PlanoSaude x : PlanoSaude.values()) {
                if (x == PlanoSaude.NAO_TENHO) continue;
                CheckBox check = new CheckBox(Formatos.rotuloPlano(x));
                check.getStyleClass().add("check-plano");
                check.setSelected(m.aceitaPlano(x));
                check.setDisable(!m.getEspecialidade().aceitaPlano(x));
                planos.put(x, check);
                checks.getChildren().add(check);
            }
            card.getChildren().addAll(Componentes.secao("Dados profissionais"),
                    grade(new CampoForm("Especialidade (não pode ser alterada)", especialidade),
                            new CampoForm("Valor-base da consulta particular (não pode ser alterado)", valorBase)),
                    new VBox(8, Componentes.rotulo("Planos de saúde aceitos", "campo-rotulo"), checks));
        }

        HBox botoes = new HBox(12, Componentes.espaco(), Componentes.secundario("Cancelar", aoCancelar),
                Componentes.acaoFinal("Salvar alterações", aoSalvar));
        botoes.setAlignment(Pos.CENTER_RIGHT);
        card.getChildren().addAll(areaErro, botoes);
        return card;
    }

    public String getNome() { return nome.getTexto(); }
    public String getEmail() { return email.getTexto(); }
    public String getTelefone() { return telefone.getTexto(); }
    public Genero getGenero() { return genero.getValue(); }
    public PlanoSaude getPlano() { return plano.getValue(); }

    public boolean nascimentoPreenchido() {
        return nascimento.getEditor().getText() != null && !nascimento.getEditor().getText().isBlank();
    }

    public LocalDate getNascimento() {
        return Datas.interpretar(nascimento.getEditor().getText());
    }

    public Set<PlanoSaude> getPlanosMarcados() {
        Set<PlanoSaude> marcados = new HashSet<>();
        planos.forEach((p, c) -> {
            if (c.isSelected()) marcados.add(p);
        });
        return marcados;
    }

    public CampoForm campoNome() { return campoNome; }
    public CampoForm campoEmail() { return campoEmail; }
    public CampoForm campoTelefone() { return campoTelefone; }
    public CampoForm campoGenero() { return campoGenero; }
    public CampoForm campoNascimento() { return campoNascimento; }

    public void limparErros() {
        areaErro.getChildren().clear();
        for (CampoForm c : new CampoForm[]{campoNome, campoEmail, campoTelefone, campoGenero, campoNascimento}) c.limparErro();
    }

    public void mostrarErroGeral(String mensagem) {
        areaErro.getChildren().setAll(Componentes.banner(Tipo.ERRO, mensagem));
    }
}
