package clinica_medica.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;

import clinica_medica.exceptions.ConsultaInvalidaException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.exceptions.EspecialidadeErradaException;
import clinica_medica.model.Agenda;
import clinica_medica.model.Consulta;
import clinica_medica.model.ListaEspera;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.repository.ConsultaRepository;
import clinica_medica.repository.ListaEsperaRepository;

/**
 * Coordena o agendamento e o cancelamento de consultas.
 * A realização da consulta ficará com os métodos que serão incorporados
 * posteriormente pelo colega responsável pelo AtendimentoService.
 */
public class ConsultaService {

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ConsultaRepository consultas;
    private final ListaEsperaRepository listasEspera;
    private final NotificacaoService notificacoes;

    public ConsultaService(
            ConsultaRepository consultas,
            ListaEsperaRepository listasEspera,
            NotificacaoService notificacoes) {

        this.consultas = Objects.requireNonNull(
                consultas, "ConsultaRepository não informado.");
        this.listasEspera = Objects.requireNonNull(
                listasEspera, "ListaEsperaRepository não informado.");
        this.notificacoes = Objects.requireNonNull(
                notificacoes, "NotificacaoService não informado.");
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
