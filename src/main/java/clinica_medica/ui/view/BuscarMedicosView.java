package clinica_medica.ui.view;

import java.util.List;
import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import clinica_medica.model.Paciente;
import clinica_medica.ui.component.CampoTexto;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.core.ResumoMedico;
import clinica_medica.ui.util.Catalogo;

/** Pesquisa de médicos por nome ou especialidade, já filtrada pelo plano do paciente. */
public class BuscarMedicosView {
    private final CampoTexto busca = new CampoTexto(Icone.BUSCAR, "Nome ou especialidade");

    public String texto() {
        return busca.getTexto();
    }

    public Node construir(String textoAtual, Catalogo.OpcaoEspecialidade filtroAtual, String mensagemFiltro,
                          List<ResumoMedico> resultados, Paciente paciente,
                          Runnable aoBuscar, Consumer<Catalogo.OpcaoEspecialidade> aoFiltrar,
                          Consumer<ResumoMedico> aoVerPerfil, Consumer<ResumoMedico> aoAgendar) {
        busca.setTexto(textoAtual);
        busca.aoPressionarEnter(aoBuscar);
        HBox.setHgrow(busca, Priority.ALWAYS);
        HBox barra = new HBox(12, busca, Componentes.primario("Buscar", aoBuscar));
        barra.setAlignment(Pos.CENTER);

        ToggleGroup grupo = new ToggleGroup();
        FlowPane chips = new FlowPane(8, 8);
        chips.getChildren().add(chip("Todos", null, filtroAtual == null, grupo, aoFiltrar));
        for (Catalogo.OpcaoEspecialidade opcao : Catalogo.ESPECIALIDADES) {
            chips.getChildren().add(chip(opcao.rotulo(), opcao, opcao == filtroAtual, grupo, aoFiltrar));
        }

        VBox lista = new VBox(14);
        for (ResumoMedico resumo : resultados) {
            lista.getChildren().add(MedicoCards.linhaBusca(resumo, paciente,
                    () -> aoVerPerfil.accept(resumo), () -> aoAgendar.accept(resumo)));
        }
        if (resultados.isEmpty()) {
            lista.getChildren().add(Componentes.estadoVazio(Icone.BUSCAR, "Nenhum médico encontrado",
                    "Tente outro nome ou especialidade, ou remova o filtro."));
        }

        return new VBox(16, barra, chips, Componentes.banner(Tipo.INFO, mensagemFiltro), lista);
    }

    private ToggleButton chip(String rotulo, Catalogo.OpcaoEspecialidade opcao, boolean selecionado,
                              ToggleGroup grupo, Consumer<Catalogo.OpcaoEspecialidade> aoFiltrar) {
        ToggleButton chip = new ToggleButton(rotulo);
        chip.getStyleClass().add("chip-filtro");
        chip.setToggleGroup(grupo);
        chip.setSelected(selecionado);
        chip.setOnAction(e -> aoFiltrar.accept(opcao));
        return chip;
    }
}
