
package clinica_medica.service;

import clinica_medica.model.Usuario;
import clinica_medica.repository.UsuarioRepository;

import java.io.IOException;
import java.util.Objects;

public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    private Usuario usuarioAutenticado;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = Objects.requireNonNull(usuarioRepository,"O repositório de usuários não foi informado.");
    }

    public void cadastrarUsuario(Usuario usuario) throws IOException {
        usuarioRepository.salvarDadosGeraisUsuario(usuario);
    }

    public Usuario autenticarUsuario(String email, String senha) throws IOException {
        usuarioAutenticado = null;

        Usuario usuario = usuarioRepository.autenticarUsuario(email, senha);

        if (usuario != null) {
            usuarioAutenticado = usuario;
        }

        return usuarioAutenticado;
    }


    public void alterarDadosUsuario(Usuario usuario) throws IOException {
        if (usuarioAutenticado == null) {
            throw new IllegalStateException("Não há usuário autenticado para realizar esta operação.");
        }

        if (usuario == null) {
            throw new IllegalArgumentException("Usuário não informado.");
        }

        if (!usuarioAutenticado.getCPF().equals(usuario.getCPF())) {
            throw new IllegalStateException("O usuário autenticado só pode alterar os próprios dados.");
        }

        usuarioRepository.atualizarDadosGeraisUsuario(usuario);
    }

    public void encerrarSessao() {
        usuarioAutenticado = null;
    }
    
    public Usuario consultarUsuarioAutenticado() {
        if (usuarioAutenticado == null) {
            throw new IllegalStateException("Não há usuário autenticado para realizar esta operação.");
        }

        return usuarioAutenticado;
    }
}
