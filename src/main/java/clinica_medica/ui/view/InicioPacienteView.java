package clinica_medica.ui.view;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import clinica_medica.model.Consulta;
import clinica_medica.ui.component.CampoTexto;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Icones;
import clinica_medica.ui.core.ResumoMedico;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Cores;
import clinica_medica.ui.util.Formatos;

/** Página inicial do paciente: busca, indicadores, especialidades, melhores médicos e próximas consultas. */
public class InicioPacienteView {

    public record Dados(String primeiroNome, LocalDate hoje, String textoDoFiltro, int totalRealizadas,
                        double mediaGeral, int proximasConsultas, List<ResumoMedico> melhores,
                        List<Consulta> proximas) {
    }

    private final CampoTexto busca = new CampoTexto(Icone.BUSCAR, "Buscar por nome ou especialidade");

    public Node construir(Dados d, Consumer<String> aoBuscar, Consumer<Catalogo.OpcaoEspecialidade> aoEscolherEspecialidade,
                          Runnable aoVerTodos, Consumer<ResumoMedico> aoVerPerfil, Consumer<ResumoMedico> aoAgendar,
                          Runnable aoVerConsultas) {
        VBox saudacao = new VBox(4, Componentes.rotulo("Olá, " + d.primeiroNome() + "!", "titulo-grande"),
                Componentes.legenda(Formatos.dataPorExtenso(d.hoje()) + " · " + d.textoDoFiltro()));

        busca.aoPressionarEnter(() -> aoBuscar.accept(busca.getTexto()));
        HBox.setHgrow(busca, Priority.ALWAYS);
        HBox barraBusca = new HBox(12, busca, Componentes.primario("Buscar", () -> aoBuscar.accept(busca.getTexto())));
        barraBusca.setAlignment(Pos.CENTER);

        HBox indicadores = new HBox(18,
                indicador(Icone.CHECK, Cores.SUCESSO, String.format("%,d", d.totalRealizadas()).replace(',', '.'),
                        "Consultas realizadas na clínica"),
                indicador(Icone.ESTRELA, Cores.ESTRELA, Formatos.nota(d.mediaGeral()), "Média geral das avaliações"),
                indicador(Icone.CALENDARIO, Cores.INFO, String.valueOf(d.proximasConsultas()), "Suas próximas consultas"));

        FlowPane especialidades = new FlowPane(14, 14);
        for (Catalogo.OpcaoEspecialidade opcao : Catalogo.ESPECIALIDADES) {
            Node icone = Componentes.iconeEmCaixa(opcao.icone(), Cores.MENTA, 34);
            icone.getStyleClass().add("icone-caixa-menta");
            HBox chip = new HBox(10, icone, Componentes.rotulo(opcao.rotulo(), "especialidade-nome"));
            chip.setAlignment(Pos.CENTER_LEFT);
            chip.getStyleClass().add("card-especialidade");
            chip.setCursor(Cursor.HAND);
            chip.setOnMouseClicked(e -> aoEscolherEspecialidade.accept(opcao));
            especialidades.getChildren().add(chip);
        }

        HBox cabecalhoMedicos = new HBox(Componentes.secao("Médicos mais bem avaliados"), Componentes.espaco(),
                Componentes.link("Ver todos", aoVerTodos));
        cabecalhoMedicos.setAlignment(Pos.CENTER_LEFT);
        HBox medicos = new HBox(18);
        for (ResumoMedico resumo : d.melhores()) {
            Node card = MedicoCards.cardCompacto(resumo, () -> aoVerPerfil.accept(resumo), () -> aoAgendar.accept(resumo));
            HBox.setHgrow(card, Priority.ALWAYS);
            ((VBox) card).setMaxWidth(Double.MAX_VALUE);
            ((VBox) card).setPrefWidth(10);
            medicos.getChildren().add(card);
        }
        if (d.melhores().isEmpty()) {
            medicos.getChildren().add(Componentes.legenda("Nenhum médico disponível para o seu plano no momento."));
        }

        VBox proximas = new VBox(12, Componentes.secao("Próximas consultas"));
        HBox cartoes = new HBox(18);
        for (Consulta consulta : d.proximas()) {
            Node card = cardConsulta(consulta, aoVerConsultas);
            HBox.setHgrow(card, Priority.ALWAYS);
            ((HBox) card).setPrefWidth(10);
            cartoes.getChildren().add(card);
        }
        if (d.proximas().isEmpty()) {
            proximas.getChildren().add(Componentes.estadoVazio(Icone.CALENDARIO, "Nenhuma consulta agendada",
                    "Pesquise um médico e agende a sua próxima consulta."));
        } else {
            if (d.proximas().size() == 1) {
                Label espaco = new Label();
                HBox.setHgrow(espaco, Priority.ALWAYS);
                espaco.setPrefWidth(10);
                cartoes.getChildren().add(espaco);
            }
            proximas.getChildren().add(cartoes);
        }

        VBox tela = new VBox(18, saudacao, barraBusca, indicadores, Componentes.secao("Especialidades"),
                especialidades, cabecalhoMedicos, medicos, proximas);
        return tela;
    }

    private Node indicador(Icone icone, String cor, String valor, String legenda) {
        HBox card = Componentes.indicador(icone, cor, valor, legenda);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setPrefWidth(10);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private Node cardConsulta(Consulta consulta, Runnable aoVerDetalhes) {
        var medico = consulta.getMedico();
        VBox textos = new VBox(3,
                Componentes.rotulo(Formatos.tituloMedico(medico), "medico-nome"),
                Componentes.legenda(Catalogo.rotulo(medico.getEspecialidade())),
                dataComIcone(consulta.getData()));
        VBox direita = new VBox(10, Componentes.badgeEstado(consulta.getEstado()),
                Componentes.link("Ver detalhes", aoVerDetalhes));
        direita.setAlignment(Pos.CENTER_RIGHT);

        HBox card = new HBox(14, Componentes.avatar(medico.getCPF(), 58), textos, Componentes.espaco(), direita);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(14, 18, 14, 14));
        return card;
    }

    static Node dataComIcone(LocalDate data) {
        HBox linha = new HBox(6, Icones.criar(Icone.CALENDARIO, 14, Cores.PRIMARIA_ESCURA),
                Componentes.rotulo(Formatos.dataComDiaSemana(data), "data-destaque"));
        linha.setAlignment(Pos.CENTER_LEFT);
        return linha;
    }
}
