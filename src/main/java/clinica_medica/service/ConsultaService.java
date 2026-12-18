package clinica_medica.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import clinica_medica.model.Conta;
import clinica_medica.exceptions.ConsultaInvalidaException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.exceptions.EspecialidadeErradaException;
import clinica_medica.model.Agenda;
import clinica_medica.model.Consulta;
import clinica_medica.model.ListaEspera;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.repository.ConsultaRepository;
import clinica_medica.repository.ListaEsperaRepository;

/**
 * Coordena o ciclo de vida das consultas: agendamento, cancelamento
 * (com promoção da lista de espera) e realização (registro das informações
 * clínicas e geração da conta, quando o paciente não tem plano).
 */
public class ConsultaService {

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ConsultaRepository consultas;
    private final ListaEsperaRepository listasEspera;
    private final NotificacaoService notificacoes;
    private final ContaService contas;


    public ConsultaService(ConsultaRepository consultas, ListaEsperaRepository listasEspera, NotificacaoService notificacoes) {
        this(consultas, listasEspera, notificacoes, null);
    }

    public ConsultaService(ConsultaRepository consultas, ListaEsperaRepository listasEspera, NotificacaoService notificacoes, ContaService contas) {
        this.consultas = Objects.requireNonNull(consultas, "ConsultaRepository não informado.");
        this.listasEspera = Objects.requireNonNull(listasEspera, "ListaEsperaRepository não informado.");
        this.notificacoes = Objects.requireNonNull(notificacoes, "NotificacaoService não informado.");
        this.contas = contas;
    }

    /**
     * Agenda uma consulta.
     *
     * @return Optional com a consulta quando ela foi agendada imediatamente;
     *         Optional.empty() quando o paciente foi colocado na lista de espera.
     */
    public Optional<Consulta> agendar(Medico medico, Paciente paciente, LocalDate data) {
        validarDadosAgendamento(medico, paciente, data);

        // Regras específicas da especialidade: idade, perfil etc.
        medico.getEspecialidade().validarPaciente(paciente);

        // O médico precisa aceitar o plano informado pelo paciente.
        if (!medico.aceitaPlano(paciente.getPlanoSaude())) {
            throw new EspecialidadeErradaException(
                    "Este médico não atende o plano de saúde do paciente!");
        }

        // A regra do trabalho impede duplicidade para médico, paciente e data.
        if (consultas.existe(medico.getCPF(), paciente.getCPF(), data)) {
            throw new ConsultaInvalidaException(
                    "Já existe uma consulta registrada para este paciente, médico e data!");
        }

        ListaEspera fila = listasEspera.buscar(medico.getCPF(), data);

        if (fila != null && fila.contemPaciente(paciente)) {
            throw new ConsultaInvalidaException(
                    "Este paciente já está na lista de espera para este médico e data!");
        }

        Agenda agenda = montarAgenda(medico, data);

        /*
         * Se já existe uma fila, o novo paciente não pode ultrapassar quem
         * chegou antes, mesmo que a agenda tenha uma vaga disponível.
         */
        if (!agenda.temVaga() || (fila != null && !fila.estaVazia())) {
            ListaEspera filaAtualizada = (fila == null)
                    ? new ListaEspera(medico, data)
                    : copiarFilaCompleta(fila);

            filaAtualizada.adicionarPaciente(paciente);
            listasEspera.salvar(filaAtualizada);
            return Optional.empty();
        }

        Consulta consulta = new Consulta(
                medico, paciente, data, medico.calcularValorConsulta());

        consultas.salvar(consulta);
        return Optional.of(consulta);
    }

    /**
     * Cancela uma consulta identificada pelo médico, paciente e data.
     *
     * @return Optional com a consulta criada para o primeiro paciente da fila,
     *         ou Optional.empty() quando não havia paciente aguardando.
     */
    public Optional<Consulta> cancelar(
            Medico medico, Paciente paciente, LocalDate data) {

        if (medico == null || paciente == null || data == null) {
            throw new DadosInvalidosException(
                    "Médico, paciente ou data não informados!");
        }

        Consulta consulta = consultas.buscar(
                medico.getCPF(), paciente.getCPF(), data);

        if (consulta == null) {
            throw new ConsultaInvalidaException("Consulta não encontrada!");
        }

        // A própria entidade impede cancelar consultas realizadas/canceladas.
        consulta.cancelarConsulta();

        try {
            consultas.salvar(consulta);
        } catch (RuntimeException e) {
            // O repositório mantém a mesma referência do objeto em memória.
            // Por isso, precisamos desfazer também a alteração no objeto.
            consulta.desfazerCancelamento();
            throw e;
        }

        return promoverPrimeiroDaFila(medico, data);
    }

        /**
     * Realiza uma consulta agendada, registrando as informações clínicas.
     * Persiste a consulta atualizada e gera a conta quando o paciente não tem plano.
     *
     * @return Optional com a conta gerada, ou Optional.empty() quando o paciente
     *         tem plano de saúde e não precisa pagar.
     */
    public Optional<Conta> realizarConsulta(
            Medico medico, Paciente paciente, LocalDate data,
            String sintomas, String diagnostico, String tratamento,
            String medicamentos, String exames, String observacoes) {

        if (medico == null || paciente == null || data == null) {
            throw new DadosInvalidosException(
                    "Médico, paciente ou data não informados!");
        }

        if (contas == null) {
            throw new IllegalStateException(
                    "ContaService não foi informado ao ConsultaService.");
        }

        Consulta consulta = consultas.buscar(
                medico.getCPF(), paciente.getCPF(), data);

        if (consulta == null) {
            throw new ConsultaInvalidaException("Consulta não encontrada!");
        }

        // O atendimento só pode ser realizado no próprio dia da consulta.
        if (consulta.getEstado() == EstadoConsulta.AGENDADA) {
            LocalDate hoje = LocalDate.now();

            if (consulta.getData().isAfter(hoje)) {
                throw new ConsultaInvalidaException(
                        "A consulta só pode ser realizada no dia agendado ("
                        + consulta.getData().format(FORMATO_DATA) + ")!");
            }

            if (consulta.getData().isBefore(hoje)) {
                throw new ConsultaInvalidaException(
                        "A data desta consulta já passou e ela não pode mais ser realizada!");
            }
        }

        // A própria entidade valida os campos clínicos e impede realizar
        // consultas canceladas ou já realizadas.
        consulta.realizarConsulta(
                sintomas, diagnostico, tratamento, medicamentos, exames, observacoes);

        try {
            consultas.salvar(consulta);
        } catch (RuntimeException e) {
            // O repositório mantém a mesma referência em memória: desfaz o objeto também.
            consulta.desfazerRealizacao();
            throw e;
        }

        try {
            return contas.gerarContaSeNecessario(consulta);
        } catch (RuntimeException erro) {
            // Compensação: sem conta, a consulta volta a AGENDADA, em memória e no arquivo.
            consulta.desfazerRealizacao();
            try {
                consultas.salvar(consulta);
            } catch (RuntimeException falhaRollback) {
                erro.addSuppressed(falhaRollback);
            }
            throw erro;
        }
    }

    /**
     * Impede a troca de plano de saúde enquanto o paciente tiver consultas
     * pendentes: consulta AGENDADA ou presença em alguma lista de espera.
     * Assim, o plano usado no agendamento/entrada na fila continua valendo
     * até o atendimento, e a promoção da fila nunca encontra um plano inválido.
     * Se o plano informado for igual ao atual, nada é bloqueado.
     */
    public void validarAlteracaoPlano(Paciente paciente, PlanoSaude novoPlano) {
        if (paciente == null || novoPlano == null) {
            throw new DadosInvalidosException("Paciente ou plano não informados!");
        }

        if (paciente.getPlanoSaude() == novoPlano) {
            return;
        }

        boolean temConsultaAgendada = consultas.listarPorPaciente(paciente.getCPF()).stream()
                .anyMatch(c -> c.getEstado() == EstadoConsulta.AGENDADA);

        boolean estaEmFila = listasEspera.listarTodas().stream()
                .anyMatch(f -> f.contemPaciente(paciente));

        if (temConsultaAgendada || estaEmFila) {
            throw new ConsultaInvalidaException(
                    "Não é possível alterar o plano de saúde enquanto houver consultas "
                    + "agendadas ou na lista de espera. Conclua ou cancele essas consultas antes.");
        }
    }

    /**
     * Impede que o médico deixe de aceitar um plano que ainda está em uso por
     * paciente com consulta AGENDADA ou na lista de espera dele. Planos que
     * ninguém pendente utiliza podem ser removidos livremente.
     * "Não tenho" é sempre aceito e nunca bloqueia.
     */
    public void validarAlteracaoPlanosAceitos(Medico medico, Set<PlanoSaude> novosPlanos) {
        if (medico == null || novosPlanos == null) {
            throw new DadosInvalidosException("Médico ou planos não informados!");
        }

        boolean emUso = consultas.listarPorMedico(medico.getCPF()).stream()
                .filter(c -> c.getEstado() == EstadoConsulta.AGENDADA)
                .anyMatch(c -> planoPerdido(c.getPaciente(), novosPlanos));

        if (!emUso) {
            emUso = listasEspera.listarTodas().stream()
                    .filter(f -> f.getMedico().getCPF().equals(medico.getCPF()))
                    .flatMap(f -> f.getPacientes().stream())
                    .anyMatch(p -> planoPerdido(p, novosPlanos));
        }

        if (emUso) {
            throw new ConsultaInvalidaException(
                    "Não é possível remover um plano de saúde que ainda é usado por pacientes com "
                    + "consultas agendadas ou na lista de espera. Conclua ou cancele essas consultas antes.");
        }
    }

    private boolean planoPerdido(Paciente paciente, Set<PlanoSaude> novosPlanos) {
        PlanoSaude plano = paciente.getPlanoSaude();
        return plano != PlanoSaude.NAO_TENHO && !novosPlanos.contains(plano);
    }

    /**
     * Encerra as pendências cuja data já passou (data anterior a {@code hoje}):
     * consultas AGENDADAS que não foram realizadas são canceladas e as listas
     * de espera daquela data são removidas. Cada paciente afetado é notificado.
     *
     * Não promove ninguém da fila: a data já passou, então não há vaga a oferecer.
     * Cada item é tratado isoladamente (uma falha não impede os demais) e a
     * notificação só é criada depois que a alteração foi persistida, então
     * executar o método novamente não duplica notificações.
     *
     * @return quantidade de consultas canceladas somada à de listas removidas
     */
    public int encerrarPendenciasVencidas(LocalDate hoje) {
        if (hoje == null) {
            throw new DadosInvalidosException("Data de referência não informada!");
        }

        int encerradas = 0;

        for (Consulta consulta : consultas.listarTodas()) {
            if (consulta.getEstado() != EstadoConsulta.AGENDADA || !consulta.getData().isBefore(hoje)) {
                continue;
            }

            try {
                consulta.cancelarConsulta();

                try {
                    consultas.salvar(consulta);
                } catch (RuntimeException falhaAoSalvar) {
                    // O repositório guarda a mesma referência em memória: desfaz também o objeto.
                    consulta.desfazerCancelamento();
                    throw falhaAoSalvar;
                }

                encerradas++;

                notificacoes.criarNotificacao(consulta.getPaciente(),
                        "Sua consulta com " + consulta.getMedico().getNomeUsuario()
                        + " marcada para " + consulta.getData().format(FORMATO_DATA)
                        + " foi cancelada automaticamente, pois a data já passou sem que ela fosse realizada.");
            } catch (RuntimeException ignorada) {
                // Segue para a próxima; se o cancelamento não foi salvo, será tentado na próxima execução.
            }
        }

        for (ListaEspera fila : listasEspera.listarTodas()) {
            if (!fila.getData().isBefore(hoje)) {
                continue;
            }

            try {
                List<Paciente> aguardando = new ArrayList<>(fila.getPacientes());

                listasEspera.remover(fila.getMedico().getCPF(), fila.getData());
                encerradas++;

                for (Paciente paciente : aguardando) {
                    try {
                        notificacoes.criarNotificacao(paciente,
                                "Você saiu da lista de espera do médico " + fila.getMedico().getNomeUsuario()
                                + " para " + fila.getData().format(FORMATO_DATA)
                                + ", pois a data já passou e nenhuma vaga foi liberada.");
                    } catch (RuntimeException ignorada) {
                        // Falha ao notificar um paciente não impede a notificação dos demais.
                    }
                }
            } catch (RuntimeException ignorada) {
                // Se a remoção falhou, a fila continua salva e será tentada novamente depois.
            }
        }

        return encerradas;
    }

    private Optional<Consulta> promoverPrimeiroDaFila(Medico medico, LocalDate data) {
        ListaEspera filaOriginal = listasEspera.buscar(medico.getCPF(), data);

        if (filaOriginal == null || filaOriginal.estaVazia()) {
            return Optional.empty();
        }

        Queue<Paciente> pacientes = filaOriginal.getPacientes();
        Paciente proximoPaciente = pacientes.peek();

        if (proximoPaciente == null) {
            return Optional.empty();
        }

        /*
         * A elegibilidade pode ter mudado desde a entrada na fila.
         * Se não for mais válida, não removemos o paciente nem avançamos a fila.
         */
        medico.getEspecialidade().validarPaciente(proximoPaciente);

        if (!medico.aceitaPlano(proximoPaciente.getPlanoSaude())) {
            throw new EspecialidadeErradaException(
                    "O plano de saúde do próximo paciente da fila não é mais aceito pelo médico.");
        }

        Consulta consultaPromovida = new Consulta(
                medico, proximoPaciente, data, medico.calcularValorConsulta());

        ListaEspera filaAtualizada = copiarFilaSemPrimeiro(filaOriginal);

        /*
         * Primeiro persistimos a fila sem o paciente promovido. A fila original
         * permanece intacta em memória e poderá ser restaurada se uma etapa
         * posterior falhar.
         */
        if (filaAtualizada.estaVazia()) {
            listasEspera.remover(medico.getCPF(), data);
        } else {
            listasEspera.salvar(filaAtualizada);
        }

        boolean consultaSalva = false;

        try {
            consultas.salvar(consultaPromovida);
            consultaSalva = true;

            String mensagem = "Uma vaga foi liberada! Sua consulta com "
                    + medico.getNomeUsuario() + " foi agendada para "
                    + data.format(FORMATO_DATA) + ".";

            notificacoes.criarNotificacao(proximoPaciente, mensagem);

            return Optional.of(consultaPromovida);

        } catch (RuntimeException erro) {
            /*
             * Compensação: se a consulta chegou a ser salva, removemos somente
             * essa nova inclusão (não a consulta que foi cancelada).
             */
            if (consultaSalva) {
                try {
                    consultas.remover(consultaPromovida);
                } catch (RuntimeException falhaRollback) {
                    erro.addSuppressed(falhaRollback);
                }
            }

            // Devolve a fila ao estado anterior, preservando a ordem FIFO.
            try {
                listasEspera.salvar(filaOriginal);
            } catch (RuntimeException falhaRollback) {
                erro.addSuppressed(falhaRollback);
            }

            throw erro;
        }
    }

    private ListaEspera copiarFilaCompleta(ListaEspera original) {
        ListaEspera copia = new ListaEspera(original.getMedico(), original.getData());

        for (Paciente paciente : original.getPacientes()) {
            copia.adicionarPaciente(paciente);
        }

        return copia;
    }

    private ListaEspera copiarFilaSemPrimeiro(ListaEspera original) {
        ListaEspera copia = new ListaEspera(original.getMedico(), original.getData());
        Iterator<Paciente> iterador = original.getPacientes().iterator();

        // Descarta somente o primeiro paciente, que será promovido.
        if (iterador.hasNext()) {
            iterador.next();
        }

        while (iterador.hasNext()) {
            copia.adicionarPaciente(iterador.next());
        }

        return copia;
    }

    private Agenda montarAgenda(Medico medico, LocalDate data) {
        Agenda agenda = new Agenda(medico, data);

        for (Consulta consulta : consultas.listarPorMedico(medico.getCPF())) {
            if (consulta.getData().equals(data)
                    && consulta.getEstado() == EstadoConsulta.AGENDADA) {
                agenda.adicionarConsulta(consulta);
            }
        }

        return agenda;
    }

    private void validarDadosAgendamento(
            Medico medico, Paciente paciente, LocalDate data) {

        if (medico == null || paciente == null || data == null) {
            throw new DadosInvalidosException(
                    "Médico, paciente ou data não informados!");
        }

        if (data.isBefore(LocalDate.now())) {
            throw new DadosInvalidosException(
                    "Não é possível agendar uma consulta em uma data passada!");
        }
    }
}
