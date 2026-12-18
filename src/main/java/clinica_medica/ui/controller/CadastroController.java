package clinica_medica.ui.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;

import javafx.scene.Node;
import javafx.scene.layout.StackPane;

import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.Especialidade;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.core.ContextoSistema;
import clinica_medica.ui.core.Navegador;
import clinica_medica.ui.view.CadastroDadosView;
import clinica_medica.ui.view.CadastroDadosView.TipoUsuario;
import clinica_medica.ui.view.CadastroMedicoView;
import clinica_medica.ui.view.CadastroPacienteView;

/**
 * Cadastro em duas etapas. As validações dos campos são feitas pelas próprias entidades
 * (Paciente/Usuario): cada campo é testado isoladamente com valores válidos nos demais,
 * para que todos os erros apareçam de uma vez, junto aos respectivos campos.
 */
public class CadastroController {
    // valores válidos usados apenas para isolar a validação de um campo por vez
    private static final String NOME_OK = "Maria Teste";
    private static final String EMAIL_OK = "teste@exemplo.com";
    private static final String SENHA_OK = "Senha@123";
    private static final String CPF_OK = "52998224725";
    private static final String TELEFONE_OK = "85988881234";

    private final ContextoSistema ctx;
    private final Navegador nav;
    private final StackPane raiz = new StackPane();
    private final CadastroDadosView etapa1;

    private String nome;
    private String email;
    private String senha;
    private String cpf;
    private String telefone;
    private Genero genero;
    private TipoUsuario tipo;

    public CadastroController(ContextoSistema ctx, Navegador nav) {
        this.ctx = ctx;
        this.nav = nav;
        this.etapa1 = new CadastroDadosView(nav::mostrarLogin, this::continuar);
        raiz.getChildren().setAll(etapa1.raiz());
    }

    public Node raiz() {
        return raiz;
    }

    // ---------- etapa 1 ----------

    private void continuar() {
        etapa1.limparErros();
        boolean valido = true;

        valido &= validar(etapa1.campoNome(), erroDe(etapa1.getNome(), EMAIL_OK, SENHA_OK, CPF_OK, TELEFONE_OK, Genero.FEMININO));
        valido &= validar(etapa1.campoEmail(), erroDe(NOME_OK, etapa1.getEmail(), SENHA_OK, CPF_OK, TELEFONE_OK, Genero.FEMININO));

        String erroSenha = erroDe(NOME_OK, EMAIL_OK, etapa1.getSenha(), CPF_OK, TELEFONE_OK, Genero.FEMININO);
        if (erroSenha != null) {
            erroSenha = "A senha deve ter 8 ou mais caracteres, com letra maiúscula, minúscula, número e símbolo (@#$%&*!?_-).";
        }
        valido &= validar(etapa1.campoSenha(), erroSenha);

        String erroCpf = erroDe(NOME_OK, EMAIL_OK, SENHA_OK, etapa1.getCpf(), TELEFONE_OK, Genero.FEMININO);
        if (erroCpf == null) erroCpf = cpfJaCadastrado(etapa1.getCpf());
        valido &= validar(etapa1.campoCpf(), erroCpf);

        valido &= validar(etapa1.campoTelefone(), erroDe(NOME_OK, EMAIL_OK, SENHA_OK, CPF_OK, etapa1.getTelefone(), Genero.FEMININO));
        valido &= validar(etapa1.campoGenero(), etapa1.getGenero() == null ? "Selecione uma opção de gênero." : null);
        valido &= validar(etapa1.campoTipo(), etapa1.getTipo() == null ? "Escolha se você é paciente ou médico." : null);

        if (!valido) {
            nav.toast(Tipo.ALERTA, "Corrija os campos destacados para continuar.");
            return;
        }

        nome = etapa1.getNome();
        email = etapa1.getEmail();
        senha = etapa1.getSenha();
        cpf = etapa1.getCpf();
        telefone = etapa1.getTelefone();
        genero = etapa1.getGenero();
        tipo = etapa1.getTipo();

        mostrarEtapa2();
    }

    private boolean validar(clinica_medica.ui.component.CampoForm campo, String erro) {
        if (erro == null) return true;
        campo.mostrarErro(erro);
        return false;
    }

    /** Devolve a mensagem da entidade quando os dados são inválidos, ou null quando estão corretos. */
    private String erroDe(String nome, String email, String senha, String cpf, String telefone, Genero genero) {
        try {
            new Paciente(nome, email, senha, cpf, telefone, genero, LocalDate.of(2000, 1, 1), PlanoSaude.NAO_TENHO);
            return null;
        } catch (IllegalArgumentException erro) {
            return erro.getMessage();
        }
    }

    private String cpfJaCadastrado(String cpfDigitado) {
        try {
            String digitos = cpfDigitado.replaceAll("\\D", "");
            return ctx.usuarioRepositorio.buscarPorCPF(digitos) != null
                    ? "Já existe um usuário cadastrado com esse CPF." : null;
        } catch (IOException | RuntimeException erro) {
            return null; // se não foi possível checar agora, o cadastro final repete a verificação
        }
    }

    // ---------- etapa 2 ----------

    private void mostrarEtapa2() {
        String tipoTexto = tipo == TipoUsuario.PACIENTE ? "Paciente" : "Médico";
        String resumo = nome + " · " + email + " · " + tipoTexto;
        Runnable aoEditar = this::voltarParaEtapa1;

        if (tipo == TipoUsuario.PACIENTE) {
            // o botão Finalizar precisa enxergar a própria view: usa uma referência
            CadastroPacienteView[] ref = new CadastroPacienteView[1];
            ref[0] = new CadastroPacienteView(resumo, aoEditar, aoEditar, () -> finalizarPaciente(ref[0]));
            raiz.getChildren().setAll(ref[0].raiz());
        } else {
            CadastroMedicoView[] ref = new CadastroMedicoView[1];
            ref[0] = new CadastroMedicoView(resumo, aoEditar, aoEditar, () -> finalizarMedico(ref[0]));
            raiz.getChildren().setAll(ref[0].raiz());
        }
    }

    private void voltarParaEtapa1() {
        etapa1.preencher(nome, email, senha, cpf, telefone, genero, tipo);
        raiz.getChildren().setAll(etapa1.raiz());
    }

    private void finalizarPaciente(CadastroPacienteView view) {
        view.limparErros();
        boolean valido = true;

        LocalDate nascimento = view.getDataNascimento();
        if (!view.dataPreenchida()) {
            view.campoData().mostrarErro("Informe a data de nascimento.");
            valido = false;
        } else if (nascimento == null) {
            view.campoData().mostrarErro("Informe uma data válida (dd/mm/aaaa).");
            valido = false;
        } else if (nascimento.isAfter(LocalDate.now())) {
            view.campoData().mostrarErro("A data de nascimento não pode estar no futuro.");
            valido = false;
        }

        PlanoSaude plano = view.getPlano();
        if (plano == null) {
            view.campoPlano().mostrarErro("Selecione um plano de saúde ou \"Não tenho\".");
            valido = false;
        }

        if (!valido) {
            view.mostrarErroGeral("Corrija os campos destacados para finalizar o cadastro.");
            return;
        }

        try {
            Paciente paciente = new Paciente(nome, email, senha, cpf, telefone, genero, nascimento, plano);
            ctx.usuarioService.cadastrarUsuario(paciente);
            entrarComAContaCriada();
        } catch (IllegalArgumentException erro) {
            view.mostrarErroGeral(erro.getMessage());
        } catch (IOException | RuntimeException erro) {
            view.mostrarErroGeral("Não foi possível salvar o cadastro: " + ControladorBase.mensagemDe(erro));
        }
    }

    private void finalizarMedico(CadastroMedicoView view) {
        view.limparErros();
        boolean valido = true;

        Especialidade especialidade = view.getEspecialidade();
        if (especialidade == null) {
            view.campoEspecialidade().mostrarErro("Escolha uma especialidade.");
            valido = false;
        }

        BigDecimal valorBase = view.getValorBase();
        if (valorBase == null || valorBase.signum() <= 0) {
            view.campoValor().mostrarErro("Informe um valor maior que zero (use apenas números e vírgula).");
            valido = false;
        }

        if (!valido) {
            view.mostrarErroGeral("Corrija os campos destacados para finalizar o cadastro.");
            return;
        }

        try {
            Medico medico = new Medico(nome, email, senha, cpf, telefone, genero,
                    especialidade, view.getPlanosSelecionados(), valorBase);
            ctx.usuarioService.cadastrarUsuario(medico);
            entrarComAContaCriada();
        } catch (IllegalArgumentException erro) {
            view.mostrarErroGeral(erro.getMessage());
        } catch (IOException | RuntimeException erro) {
            view.mostrarErroGeral("Não foi possível salvar o cadastro: " + ControladorBase.mensagemDe(erro));
        }
    }

    /** Cria a sessão com a conta recém-criada e abre a página inicial do perfil. */
    private void entrarComAContaCriada() throws IOException {
        ctx.usuarioService.autenticarUsuario(email, senha);
        nav.entrarNoSistema();
        nav.toast(Tipo.SUCESSO, "Conta criada com sucesso! Bem-vindo(a) à VidaPlena.");
    }
}
