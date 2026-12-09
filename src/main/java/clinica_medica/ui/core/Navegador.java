package clinica_medica.ui.core;

import java.time.LocalDate;
import java.util.List;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.model.Usuario;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.controller.AgendarConsultaController;
import clinica_medica.ui.controller.AvaliacoesMedicoController;
import clinica_medica.ui.controller.BuscarMedicosController;
import clinica_medica.ui.controller.CadastroController;
import clinica_medica.ui.controller.ConsultasMedicoController;
import clinica_medica.ui.controller.ContasController;
import clinica_medica.ui.controller.EstatisticasController;
import clinica_medica.ui.controller.InicioMedicoController;
import clinica_medica.ui.controller.InicioPacienteController;
import clinica_medica.ui.controller.LoginController;
import clinica_medica.ui.controller.MeusDadosController;
import clinica_medica.ui.controller.MinhasConsultasController;
import clinica_medica.ui.controller.NotificacoesController;
import clinica_medica.ui.controller.PerfilMedicoController;
import clinica_medica.ui.controller.ProntuarioController;
import clinica_medica.ui.controller.RealizarConsultaController;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Formatos;
import clinica_medica.ui.view.CascaView;
import clinica_medica.ui.view.CascaView.ItemMenu;

/**
 * Controla a navegação: telas de login/cadastro em tela cheia e, depois do login, a casca com menu
 * lateral (diferente para paciente e médico — itens de um perfil nunca aparecem no outro).
 */
public class Navegador {
    private static final String CSS = "/css/clinica.css";

    private final Stage palco;
    private final ContextoSistema ctx;
    private Scene cena;
    private CascaView casca;

    public Navegador(Stage palco, ContextoSistema ctx) {
        this.palco = palco;
        this.ctx = ctx;
    }

    public ContextoSistema contexto() {
        return ctx;
    }

    public void iniciar() {
        mostrarLogin();
        palco.show();
    }

    // ---------- telas em tela cheia ----------

    private void definirRaiz(Parent raiz) {
        if (cena == null) {
            cena = new Scene(raiz, palco.getWidth(), palco.getHeight());
            cena.getStylesheets().add(getClass().getResource(CSS).toExternalForm());
            palco.setScene(cena);
        } else {
            cena.setRoot(raiz);
        }
    }

    public void mostrarLogin() {
        casca = null;
        definirRaiz((Parent) new LoginController(ctx, this).raiz());
    }

    public void mostrarCadastro() {
        casca = null;
        definirRaiz((Parent) new CadastroController(ctx, this).raiz());
    }

    public void sair() {
        ctx.usuarioService.encerrarSessao();
        mostrarLogin();
    }

    // ---------- casca ----------

    public void entrarNoSistema() {
        boolean medico = ctx.autenticadoComoMedico();
        List<ItemMenu> itens = medico
                ? List.of(new ItemMenu("inicio", "Início", Icone.HOME),
                new ItemMenu("consultas", "Consultas", Icone.CALENDARIO),
                new ItemMenu("avaliacoes", "Avaliações recebidas", Icone.ESTRELA),
                new ItemMenu("notificacoes", "Notificações", Icone.SINO),
                new ItemMenu("estatisticas", "Estatísticas", Icone.GRAFICO),
                new ItemMenu("dados", "Meus dados", Icone.USUARIO))
                : List.of(new ItemMenu("inicio", "Início", Icone.HOME),
                new ItemMenu("buscar", "Buscar médicos", Icone.BUSCAR),
                new ItemMenu("agendar", "Agendar consulta", Icone.MAIS),
                new ItemMenu("consultas", "Minhas consultas", Icone.CALENDARIO),
                new ItemMenu("prontuario", "Prontuário", Icone.PRONTUARIO),
                new ItemMenu("contas", "Contas", Icone.CARTEIRA),
                new ItemMenu("notificacoes", "Notificações", Icone.SINO),
                new ItemMenu("estatisticas", "Estatísticas", Icone.GRAFICO),
                new ItemMenu("dados", "Meus dados", Icone.USUARIO));

        casca = new CascaView(itens, medico ? "Área do médico" : "Área do paciente",
                this::irPara, this::sair, () -> irPara("notificacoes"));
        definirRaiz(casca.raiz());
        atualizarUsuarioNoTopo();
        irPara("inicio");
    }

    public void atualizarUsuarioNoTopo() {
        if (casca == null) return;
        Usuario u = ctx.usuarioAutenticado();
        if (u instanceof Medico m) {
            casca.definirUsuario(Formatos.tituloMedico(m), Catalogo.rotulo(m.getEspecialidade()));
        } else if (u instanceof clinica_medica.model.Paciente p) {
            casca.definirUsuario(p.getNomeUsuario(), "Paciente · " + Formatos.planoDoUsuario(p.getPlanoSaude()));
        }
    }

    /** Atualiza o contador do sino com as notificações não lidas do paciente. */
    public void atualizarSino() {
        if (casca == null) return;
        int naoLidas = 0;
        if (!ctx.autenticadoComoMedico()) {
            naoLidas = ctx.notificacaoService.listarNaoLidas(ctx.pacienteAutenticado()).size();
        }
        casca.definirNotificacoes(naoLidas);
    }

    public void irPara(String chave) {
        boolean medico = ctx.autenticadoComoMedico();
        Tela tela = switch (chave) {
            case "inicio" -> medico ? new InicioMedicoController(ctx, this) : new InicioPacienteController(ctx, this);
            case "buscar" -> new BuscarMedicosController(ctx, this, "", null);
            case "agendar" -> new AgendarConsultaController(ctx, this, null);
            case "consultas" -> medico ? new ConsultasMedicoController(ctx, this) : new MinhasConsultasController(ctx, this);
            case "prontuario" -> new ProntuarioController(ctx, this);
            case "contas" -> new ContasController(ctx, this);
            case "notificacoes" -> new NotificacoesController(ctx, this);
            case "estatisticas" -> new EstatisticasController(ctx, this);
            case "avaliacoes" -> new AvaliacoesMedicoController(ctx, this);
            case "dados" -> new MeusDadosController(ctx, this);
            default -> throw new IllegalArgumentException("Tela desconhecida: " + chave);
        };
        mostrar(tela);
    }

    public void irBuscarMedicos(String texto, Catalogo.OpcaoEspecialidade filtro) {
        mostrar(new BuscarMedicosController(ctx, this, texto, filtro));
    }

    public void irPerfilMedico(Medico medico) {
        mostrar(new PerfilMedicoController(ctx, this, medico));
    }

    public void irAgendar(Medico medico) {
        mostrar(new AgendarConsultaController(ctx, this, medico));
    }

    public void irRealizarConsulta(Consulta consulta) {
        mostrar(new RealizarConsultaController(ctx, this, consulta));
    }

    public void irMinhasConsultas(int aba) {
        mostrar(new MinhasConsultasController(ctx, this, aba));
    }

    public void irConsultasMedico(LocalDate dia) {
        mostrar(new ConsultasMedicoController(ctx, this, dia));
    }

    private void mostrar(Tela tela) {
        casca.mostrar(tela.titulo(), tela.chaveMenu(), tela.raiz());
        tela.aoExibir();
        atualizarSino();
    }

    // ---------- modal e avisos ----------

    public void modal(Node cartao) {
        if (casca != null) casca.mostrarModal(cartao);
    }

    public void fecharModal() {
        if (casca != null) casca.fecharModal();
    }

    public void toast(Tipo tipo, String mensagem) {
        if (casca != null) casca.toast(tipo, mensagem);
    }
}
