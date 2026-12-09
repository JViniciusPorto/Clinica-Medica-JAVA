package clinica_medica.ui.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import clinica_medica.model.Conta;
import clinica_medica.model.Medico;
import clinica_medica.model.enums.SituacaoPagamento;
import clinica_medica.ui.component.Componentes;
import clinica_medica.ui.component.Icone;
import clinica_medica.ui.component.TabelaSimples;
import clinica_medica.ui.component.Tipo;
import clinica_medica.ui.util.Catalogo;
import clinica_medica.ui.util.Cores;
import clinica_medica.ui.util.Formatos;

/** Contas do paciente: pendentes (com botão Pagar) e pagas; paciente com plano vê cobertura. */
public class ContasView {

    /** Linha já resolvida para exibição (contas reais ou cobertura do plano). */
    public record LinhaPaga(Medico medico, LocalDate dataConsulta, BigDecimal valor, String acao) {}

    private static final double[] LARGURAS = {30, 18, 14, 14, 24};

    public Node construir(BigDecimal totalPendente, BigDecimal totalPago, String avisoPlano,
                          List<Conta> pendentes, List<LinhaPaga> pagas, Consumer<Conta> aoPagar) {
        HBox indicadores = new HBox(18,
                indicador(Icone.AMPULHETA, Cores.ALERTA, Formatos.moeda(totalPendente), "Contas pendentes"),
                indicador(Icone.CHECK, Cores.SUCESSO, Formatos.moeda(totalPago), "Contas pagas"));
        if (avisoPlano != null) {
            var banner = Componentes.banner(Tipo.SUCESSO, avisoPlano);
            HBox.setHgrow(banner, Priority.ALWAYS);
            banner.setMaxWidth(Double.MAX_VALUE);
            indicadores.getChildren().add(banner);
        }

        VBox pendentesBox = new VBox(10, Componentes.secao("Pendentes"));
        if (pendentes.isEmpty()) {
            VBox vazio = Componentes.estadoVazio(Icone.CHECK, "Nenhuma conta pendente", "Você não tem pagamentos em aberto.");
            pendentesBox.getChildren().add(vazio);
        } else {
            TabelaSimples tabela = new TabelaSimples(LARGURAS, "MÉDICO", "DATA DA CONSULTA", "VALOR", "SITUAÇÃO", "AÇÃO");
            for (Conta conta : pendentes) {
                Medico m = conta.getConsulta().getMedico();
                tabela.adicionarLinha(celulaMedico(m), Componentes.rotulo(Formatos.data(conta.getConsulta().getData()), "tabela-texto"),
                        Componentes.rotulo(Formatos.moeda(conta.getValor()), "tabela-valor"),
                        Componentes.badgeSituacao(SituacaoPagamento.PENDENTE),
                        Componentes.primario("Pagar", () -> aoPagar.accept(conta)));
            }
            pendentesBox.getChildren().add(tabela);
        }

        VBox pagasBox = new VBox(10, Componentes.secao("Pagas"));
        if (pagas.isEmpty()) {
            pagasBox.getChildren().add(Componentes.estadoVazio(Icone.CARTEIRA, "Nenhuma conta paga", "Os pagamentos realizados aparecerão aqui."));
        } else {
            TabelaSimples tabela = new TabelaSimples(LARGURAS, "MÉDICO", "DATA DA CONSULTA", "VALOR", "SITUAÇÃO", "AÇÃO");
            for (LinhaPaga linha : pagas) {
                tabela.adicionarLinha(celulaMedico(linha.medico()),
                        Componentes.rotulo(Formatos.data(linha.dataConsulta()), "tabela-texto"),
                        Componentes.rotulo(Formatos.moeda(linha.valor()), "tabela-valor"),
                        Componentes.badgeSituacao(SituacaoPagamento.PAGA),
                        Componentes.rotulo(linha.acao(), "tabela-texto"));
            }
            pagasBox.getChildren().add(tabela);
        }
        return new VBox(18, indicadores, pendentesBox, pagasBox);
    }

    private Node indicador(Icone icone, String cor, String valor, String legenda) {
        HBox card = Componentes.indicador(icone, cor, valor, legenda);
        card.setPrefWidth(280);
        card.setMinWidth(260);
        return card;
    }

    private Node celulaMedico(Medico m) {
        VBox textos = new VBox(1, Componentes.rotulo(Formatos.tituloMedico(m), "tabela-nome"),
                Componentes.legenda(Catalogo.rotulo(m.getEspecialidade())));
        HBox caixa = new HBox(10, Componentes.avatar(m.getCPF(), 34), textos);
        caixa.setAlignment(Pos.CENTER_LEFT);
        return caixa;
    }

    /** Modal simulado: sem cartão, sem banco. */
    public Node modalPagamento(Conta conta, Runnable aoCancelar, Runnable aoConfirmar) {
        Medico m = conta.getConsulta().getMedico();
        VBox dados = new VBox(10, linha("Médico", Formatos.tituloMedico(m)),
                linha("Consulta", Catalogo.rotulo(m.getEspecialidade()) + " · " + Formatos.data(conta.getConsulta().getData())),
                linha("Valor", Formatos.moeda(conta.getValor())));
        dados.getStyleClass().add("faixa-valor");
        dados.setPadding(new javafx.geometry.Insets(14));
        VBox corpo = new VBox(12, Componentes.legenda("Simulação — sem integração bancária"), dados);
        return Componentes.cartaoModal("Confirmar pagamento", 480, corpo,
                Componentes.secundario("Cancelar", aoCancelar), Componentes.acaoFinal("Confirmar pagamento", aoConfirmar));
    }

    private Node linha(String rotulo, String valor) {
        Label v = Componentes.rotulo(valor, "resumo-valor");
        HBox linha = new HBox(Componentes.legenda(rotulo), Componentes.espaco(), v);
        linha.setAlignment(Pos.CENTER_LEFT);
        return linha;
    }
}
