package clinica_medica.ui.controller;

import java.io.IOException;
import java.time.LocalDate;

import javafx.scene.Node;

import clinica_medica.model.Usuario;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.view.LoginView;

/** Autentica pelo UsuarioService; credenciais inválidas mantêm o usuário na tela com a mensagem de erro. */
public class LoginController {
    private final ContextoSistema ctx;
    private final Navegador nav;
    private final LoginView view;

    public LoginController(ContextoSistema ctx, Navegador nav) {
        this.ctx = ctx;
        this.nav = nav;
        this.view = new LoginView(this::entrar, nav::mostrarCadastro);
    }

    public Node raiz() {
        return view.raiz();
    }

    private void entrar() {
        view.limparErros();
        String email = view.getEmail().trim();
        String senha = view.getSenha();

        if (email.isEmpty() || senha.isEmpty()) {
            view.mostrarErro("Informe o e-mail e a senha para entrar.", true);
            return;
        }

        try {
            Usuario usuario = ctx.usuarioService.autenticarUsuario(email, senha);
            if (usuario == null) {
                view.mostrarErro("E-mail ou senha inválidos. Verifique os dados e tente novamente.", true);
                return;
            }
            // Cobre o app aberto na virada do dia: encerra pendências vencidas antes de mostrar as telas
            ctx.consultaService.encerrarPendenciasVencidas(LocalDate.now());
            nav.entrarNoSistema();
        } catch (IOException | RuntimeException erro) {
            view.mostrarErro("Não foi possível acessar os dados do sistema: "
                    + ControladorBase.mensagemDe(erro), false);
        }
    }
}
