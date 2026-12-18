package clinica_medica.ui.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.Usuario;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.view.MeusDadosView;

/**
 * O usuário só altera os próprios dados (o UsuarioService confere o CPF da sessão). Os novos valores são
 * validados pelas entidades num objeto candidato; só depois de gravar com sucesso a sessão é atualizada.
 */
public class MeusDadosController extends ControladorBase {
    private MeusDadosView view = new MeusDadosView();

    public MeusDadosController(ContextoSistema ctx, Navegador nav) {
        super(ctx, nav);
        mostrarLeitura();
    }

    @Override
    public String titulo() {
        return "Meus dados";
    }

    @Override
    public String chaveMenu() {
        return "dados";
    }

    private void mostrarLeitura() {
        view = new MeusDadosView();
        renderizar(view.construirLeitura(ctx.usuarioAutenticado(), this::mostrarEdicao));
    }

    private void mostrarEdicao() {
        view = new MeusDadosView();
        renderizar(view.construirEdicao(ctx.usuarioAutenticado(), this::salvar, this::mostrarLeitura));
    }

    private String erro(Supplier<Usuario> construcao) {
        try {
            construcao.get();
            return null;
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    // ---------- candidatos (validam sem alterar a sessão) ----------

    private Paciente candidato(Paciente a, String nome, String email, String tel, Genero g, LocalDate nasc, PlanoSaude plano) {
        return new Paciente(nome, email, null, a.getCPF(), tel, g, a.getSenhaHash(), nasc, plano);
    }

    private Medico candidato(Medico a, String nome, String email, String tel, Genero g, Set<PlanoSaude> planos) {
        return new Medico(nome, email, null, a.getCPF(), tel, g, a.getSenhaHash(), a.getEspecialidade(), planos, a.getValorBase());
    }

    private void salvar() {
        view.limparErros();
        Usuario atual = ctx.usuarioAutenticado();
        String nome = view.getNome();
        String email = view.getEmail();
        String tel = view.getTelefone();
        Genero genero = view.getGenero();
        boolean valido = true;

        if (atual instanceof Paciente p) {
            LocalDate nasc = view.getNascimento();
            valido &= marcar(view.campoNome(), erro(() -> candidato(p, nome, p.getEmail(), p.getTelefone(), p.getGenero(), p.getDataNascimento(), p.getPlanoSaude())));
            valido &= marcar(view.campoEmail(), erro(() -> candidato(p, p.getNomeUsuario(), email, p.getTelefone(), p.getGenero(), p.getDataNascimento(), p.getPlanoSaude())));
            valido &= marcar(view.campoTelefone(), erro(() -> candidato(p, p.getNomeUsuario(), p.getEmail(), tel, p.getGenero(), p.getDataNascimento(), p.getPlanoSaude())));
            valido &= marcar(view.campoGenero(), erro(() -> candidato(p, p.getNomeUsuario(), p.getEmail(), p.getTelefone(), genero, p.getDataNascimento(), p.getPlanoSaude())));
            String erroData = !view.nascimentoPreenchido() ? "Informe a data de nascimento."
                    : nasc == null ? "Informe uma data válida (dd/mm/aaaa)."
                    : erro(() -> candidato(p, p.getNomeUsuario(), p.getEmail(), p.getTelefone(), p.getGenero(), nasc, p.getPlanoSaude()));
            valido &= marcar(view.campoNascimento(), erroData);
            if (!valido) return;

            try {
                ctx.consultaService.validarAlteracaoPlano(p, view.getPlano());
                Paciente novo = candidato(p, nome, email, tel, genero, nasc, view.getPlano());
                ctx.usuarioService.alterarDadosUsuario(novo);
                p.alterarNomeUsuario(nome);
                p.alterarEmail(email);
                p.alterarTelefone(tel);
                p.alterarGenero(genero);
                p.alterarDataNascimento(nasc);
                p.alterarPlanoSaude(view.getPlano());
            } catch (IllegalArgumentException | IllegalStateException | IOException erro) {
                view.mostrarErroGeral(ControladorBase.mensagemDe(erro));
                return;
            }
        } else if (atual instanceof Medico m) {
            Set<PlanoSaude> marcados = view.getPlanosMarcados();
            valido &= marcar(view.campoNome(), erro(() -> candidato(m, nome, m.getEmail(), m.getTelefone(), m.getGenero(), m.getPlanosAceitos())));
            valido &= marcar(view.campoEmail(), erro(() -> candidato(m, m.getNomeUsuario(), email, m.getTelefone(), m.getGenero(), m.getPlanosAceitos())));
            valido &= marcar(view.campoTelefone(), erro(() -> candidato(m, m.getNomeUsuario(), m.getEmail(), tel, m.getGenero(), m.getPlanosAceitos())));
            valido &= marcar(view.campoGenero(), erro(() -> candidato(m, m.getNomeUsuario(), m.getEmail(), m.getTelefone(), genero, m.getPlanosAceitos())));
            if (!valido) return;

            try {
                ctx.consultaService.validarAlteracaoPlanosAceitos(m, marcados);
                Medico novo = candidato(m, nome, email, tel, genero, marcados);
                ctx.usuarioService.alterarDadosUsuario(novo);
                m.alterarNomeUsuario(nome);
                m.alterarEmail(email);
                m.alterarTelefone(tel);
                m.alterarGenero(genero);
                for (PlanoSaude plano : new HashSet<>(m.getPlanosAceitos())) {
                    if (plano != PlanoSaude.NAO_TENHO && !marcados.contains(plano)) m.removerPlano(plano);
                }
                for (PlanoSaude plano : marcados) m.adicionarPlanoAceito(plano);
            } catch (IllegalArgumentException | IllegalStateException | IOException erro) {
                view.mostrarErroGeral(ControladorBase.mensagemDe(erro));
                return;
            }
        }
        nav.atualizarUsuarioNoTopo();
        sucesso("Dados atualizados com sucesso.");
        mostrarLeitura();
    }

    private boolean marcar(clinica_medica.ui.component.CampoForm campo, String mensagem) {
        if (mensagem == null) return true;
        campo.mostrarErro(mensagem);
        return false;
    }
}
