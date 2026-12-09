package clinica_medica.ui.controller;

import javafx.scene.Node;
import javafx.scene.layout.StackPane;

import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.core.Tela;

/**
 * Base dos controllers das telas dentro da casca. A tela é redesenhada por inteiro (a view é uma
 * função dos dados) sempre que o estado muda; falhas dos services viram avisos na interface.
 */
public abstract class ControladorBase implements Tela {
    protected final ContextoSistema ctx;
    protected final Navegador nav;
    private final StackPane raiz = new StackPane();

    protected ControladorBase(ContextoSistema ctx, Navegador nav) {
        this.ctx = ctx;
        this.nav = nav;
    }

    @Override
    public Node raiz() {
        return raiz;
    }

    protected void renderizar(Node conteudo) {
        raiz.getChildren().setAll(conteudo);
    }

    /** Texto compreensível para o usuário a partir de uma exceção dos services. */
    public static String mensagemDe(Throwable erro) {
        String mensagem = erro.getMessage();
        if (mensagem == null || mensagem.isBlank()) {
            return "Não foi possível concluir a operação.";
        }
        return mensagem;
    }

    protected void falha(Throwable erro) {
        nav.toast(Tipo.ERRO, mensagemDe(erro));
    }

    protected void sucesso(String mensagem) {
        nav.toast(Tipo.SUCESSO, mensagem);
    }
}
