package clinica_medica.ui.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import clinica_medica.ui.component.CampoForm;
import clinica_medica.ui.component.CampoTexto;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Icones;
import clinica_medica.ui.component.Tipo;

/** Tela de login (estado normal e erro de credenciais). */
public class LoginView {
    private final StackPane raiz = new StackPane();
    private final CampoTexto email = new CampoTexto(Icone.EMAIL, "seuemail@exemplo.com");
    private final CampoTexto senha = new CampoTexto(Icone.CADEADO, "Digite sua senha", true);
    private final CampoForm campoEmail = new CampoForm("E-mail", email);
    private final CampoForm campoSenha = new CampoForm("Senha", senha);
    private final VBox areaErro = new VBox();

    public LoginView(Runnable aoEntrar, Runnable aoCadastrar) {
        StackPane marca = new StackPane(Icones.criar(Icone.CRUZ, 26, "#FFFFFF"));
        marca.getStyleClass().add("logo-marca");
        marca.setMinSize(52, 52);
        marca.setMaxSize(52, 52);
        VBox nomes = new VBox(0, Componentes.rotulo("VidaPlena", "login-logo-nome"),
                Componentes.rotulo("CLÍNICA MÉDICA", "login-logo-sub"));
        HBox logo = new HBox(12, marca, nomes);
        logo.setAlignment(Pos.CENTER);

        Label titulo = Componentes.rotulo("Bem-vindo(a) de volta", "login-titulo");
        Label subtitulo = Componentes.rotulo("Acesse sua conta para continuar", "legenda");
        VBox cabecalho = new VBox(6, titulo, subtitulo);
        cabecalho.setAlignment(Pos.CENTER);

        Button entrar = Componentes.primario("Entrar", aoEntrar);
        entrar.setMaxWidth(Double.MAX_VALUE);
        entrar.setDefaultButton(true);
        Button cadastrar = Componentes.secundario("Cadastrar-se", aoCadastrar);
        cadastrar.setMaxWidth(Double.MAX_VALUE);

        Region linhaEsq = new Region();
        Region linhaDir = new Region();
        linhaEsq.getStyleClass().add("divisor");
        linhaDir.getStyleClass().add("divisor");
        HBox.setHgrow(linhaEsq, javafx.scene.layout.Priority.ALWAYS);
        HBox.setHgrow(linhaDir, javafx.scene.layout.Priority.ALWAYS);
        HBox ou = new HBox(12, linhaEsq, Componentes.legenda("ou"), linhaDir);
        ou.setAlignment(Pos.CENTER);

        VBox cartao = new VBox(18, logo, cabecalho, areaErro, campoEmail, campoSenha, entrar, ou, cadastrar);
        cartao.getStyleClass().addAll("card", "card-login");
        cartao.setPadding(new Insets(36, 40, 36, 40));
        cartao.setMaxWidth(460);
        cartao.setMaxHeight(Region.USE_PREF_SIZE);

        Label rodape = Componentes.legenda("Clínica VidaPlena · Sistema de gerenciamento de consultas");
        VBox coluna = new VBox(18, cartao, rodape);
        coluna.setAlignment(Pos.CENTER);
        raiz.getChildren().add(coluna);
        raiz.getStyleClass().add("tela-fundo");

        email.aoPressionarEnter(() -> senha.entrada().requestFocus());
        senha.aoPressionarEnter(aoEntrar);
    }

    public Node raiz() {
        return raiz;
    }

    public String getEmail() {
        return email.getTexto();
    }

    public String getSenha() {
        return senha.getTexto();
    }

    /** Banner vermelho com ícone e texto; os campos ficam com borda de erro e o usuário continua na tela. */
    public void mostrarErro(String mensagem, boolean marcarCampos) {
        areaErro.getChildren().setAll(Componentes.banner(Tipo.ERRO, mensagem));
        if (marcarCampos) {
            campoEmail.mostrarErro("Verifique este campo.");
            campoSenha.mostrarErro("Verifique este campo.");
        }
    }

    public void limparErros() {
        areaErro.getChildren().clear();
        campoEmail.limparErro();
        campoSenha.limparErro();
    }

    public void focarEmail() {
        email.entrada().requestFocus();
    }
}
