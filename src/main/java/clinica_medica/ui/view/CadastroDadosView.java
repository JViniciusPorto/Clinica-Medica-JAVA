package clinica_medica.ui.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.layout.ColumnConstraints;

import clinica_medica.model.enums.Genero;
import clinica_medica.ui.component.CampoForm;
import clinica_medica.ui.component.CampoTexto;
import clinica_medica.ui.component.CartaoSelecao;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.util.Formatos;

/** Cadastro, etapa 1: dados pessoais e tipo de usuário (paciente ou médico). */
public class CadastroDadosView {
    public enum TipoUsuario { PACIENTE, MEDICO }

    private final CampoTexto nome = new CampoTexto(Icone.USUARIO, "Nome completo");
    private final CampoTexto email = new CampoTexto(Icone.EMAIL, "seuemail@exemplo.com");
    private final CampoTexto senha = new CampoTexto(Icone.CADEADO, "Crie uma senha", true);
    private final CampoTexto cpf = new CampoTexto(null, "000.000.000-00");
    private final CampoTexto telefone = new CampoTexto(Icone.TELEFONE, "(85) 98888-1234");

    private final CampoForm campoNome = new CampoForm("Nome completo", nome);
    private final CampoForm campoEmail = new CampoForm("E-mail", email);
    private final CampoForm campoSenha = new CampoForm("Senha", senha);
    private final CampoForm campoCpf = new CampoForm("CPF", cpf);
    private final CampoForm campoTelefone = new CampoForm("Telefone", telefone);

    private final ToggleGroup grupoGenero = new ToggleGroup();
    private final ToggleGroup grupoTipo = new ToggleGroup();
    private final CampoForm campoGenero;
    private final CampoForm campoTipo;
    private final Node raiz;

    public CadastroDadosView(Runnable aoVoltar, Runnable aoContinuar) {
        HBox generos = new HBox(12);
        for (Genero genero : Genero.values()) {
            CartaoSelecao<Genero> cartao = new CartaoSelecao<>(genero, Formatos.rotuloGenero(genero), null, null, grupoGenero);
            HBox.setHgrow(cartao, Priority.ALWAYS);
            generos.getChildren().add(cartao);
        }
        campoGenero = new CampoForm("Gênero", generos);

        HBox tipos = new HBox(12);
        CartaoSelecao<TipoUsuario> paciente = new CartaoSelecao<>(TipoUsuario.PACIENTE, "Sou paciente",
                "Agendar, ver prontuário e pagar contas", Icone.USUARIO, grupoTipo);
        CartaoSelecao<TipoUsuario> medico = new CartaoSelecao<>(TipoUsuario.MEDICO, "Sou médico",
                "Atender e acompanhar avaliações", Icone.ESTETOSCOPIO, grupoTipo);
        HBox.setHgrow(paciente, Priority.ALWAYS);
        HBox.setHgrow(medico, Priority.ALWAYS);
        tipos.getChildren().addAll(paciente, medico);
        campoTipo = new CampoForm("Tipo de usuário", tipos);

        GridPane grade = new GridPane();
        grade.setHgap(16);
        grade.setVgap(14);
        ColumnConstraints metade = new ColumnConstraints();
        metade.setPercentWidth(50);
        grade.getColumnConstraints().addAll(metade, metade);
        grade.add(campoNome, 0, 0, 2, 1);
        grade.add(campoEmail, 0, 1);
        grade.add(campoSenha, 1, 1);
        grade.add(campoCpf, 0, 2);
        grade.add(campoTelefone, 1, 2);

        VBox conteudo = new VBox(16,
                Componentes.secao("Dados pessoais"), grade,
                campoGenero,
                new Region(),
                campoTipo,
                botoes(aoVoltar, aoContinuar));
        conteudo.getChildren().get(3).getStyleClass().add("divisor");
        ((Region) conteudo.getChildren().get(3)).setPrefHeight(1);
        ((Region) conteudo.getChildren().get(3)).setMinHeight(1);
        ((Region) conteudo.getChildren().get(3)).setMaxHeight(1);
        raiz = CadastroLayout.montar(1, conteudo);
    }

    private HBox botoes(Runnable aoVoltar, Runnable aoContinuar) {
        HBox caixa = new HBox(12, Componentes.secundario("Voltar", aoVoltar), Componentes.espaco(),
                Componentes.primario("Continuar", aoContinuar));
        caixa.setAlignment(Pos.CENTER_LEFT);
        caixa.setPadding(new Insets(8, 0, 0, 0));
        return caixa;
    }

    public Node raiz() {
        return raiz;
    }

    // ---------- leitura ----------

    public String getNome() { return nome.getTexto(); }
    public String getEmail() { return email.getTexto(); }
    public String getSenha() { return senha.getTexto(); }
    public String getCpf() { return cpf.getTexto(); }
    public String getTelefone() { return telefone.getTexto(); }

    @SuppressWarnings("unchecked")
    public Genero getGenero() {
        return grupoGenero.getSelectedToggle() == null ? null
                : ((CartaoSelecao<Genero>) grupoGenero.getSelectedToggle()).getValor();
    }

    @SuppressWarnings("unchecked")
    public TipoUsuario getTipo() {
        return grupoTipo.getSelectedToggle() == null ? null
                : ((CartaoSelecao<TipoUsuario>) grupoTipo.getSelectedToggle()).getValor();
    }

    // ---------- restauração (botão "Editar" da etapa 2) ----------

    public void preencher(String nomeValor, String emailValor, String senhaValor, String cpfValor,
                          String telefoneValor, Genero genero, TipoUsuario tipo) {
        nome.setTexto(nomeValor);
        email.setTexto(emailValor);
        senha.setTexto(senhaValor);
        cpf.setTexto(cpfValor);
        telefone.setTexto(telefoneValor);
        for (var toggle : grupoGenero.getToggles()) {
            if (((CartaoSelecao<?>) toggle).getValor() == genero) toggle.setSelected(true);
        }
        for (var toggle : grupoTipo.getToggles()) {
            if (((CartaoSelecao<?>) toggle).getValor() == tipo) toggle.setSelected(true);
        }
    }

    // ---------- erros junto aos campos ----------

    public CampoForm campoNome() { return campoNome; }
    public CampoForm campoEmail() { return campoEmail; }
    public CampoForm campoSenha() { return campoSenha; }
    public CampoForm campoCpf() { return campoCpf; }
    public CampoForm campoTelefone() { return campoTelefone; }
    public CampoForm campoGenero() { return campoGenero; }
    public CampoForm campoTipo() { return campoTipo; }

    public void limparErros() {
        for (CampoForm campo : new CampoForm[]{campoNome, campoEmail, campoSenha, campoCpf,
                campoTelefone, campoGenero, campoTipo}) {
            campo.limparErro();
        }
    }
}
