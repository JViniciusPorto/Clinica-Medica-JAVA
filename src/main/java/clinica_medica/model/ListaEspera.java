package clinica_medica.model;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Queue;

import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.exceptions.EspecialidadeErradaException;
import clinica_medica.model.enums.PlanoSaude;

public class ListaEspera {

    private final Medico medico;
    private final LocalDate data;
    private final Queue<Paciente> pacientes;

    public ListaEspera(Medico medico, LocalDate data) {
        if (medico == null) {
            throw new DadosInvalidosException("Médico não informado!");
        }

        if (data == null) {
            throw new DadosInvalidosException("Data não informada!");
        }

        this.medico = medico;
        this.data = data;
        this.pacientes = new ArrayDeque<>();
    }

    public void adicionarPaciente(Paciente paciente) {
        if (paciente == null) {
            throw new DadosInvalidosException("Paciente não informado!");
        }

        if (paciente.getPlanoSaude() != PlanoSaude.NAO_TENHO && !medico.aceitaPlano(paciente.getPlanoSaude())) {
            throw new EspecialidadeErradaException(
                "Este médico não atende o plano de saúde do paciente!");
        }

        if (contemPaciente(paciente)) {
            throw new DadosInvalidosException(
                    "Este paciente já está na lista de espera!");
        }

        pacientes.offer(paciente);
    }

    public Paciente promoverProximo() {
        return pacientes.poll();
    }

    public boolean contemPaciente(Paciente paciente) {
        if (paciente == null) {
            return false;
        }

        return pacientes.stream().anyMatch(p ->
                p.getCPF().equals(paciente.getCPF()));
    }

    public boolean estaVazia() {
        return pacientes.isEmpty();
    }

    public int tamanho() {
        return pacientes.size();
    }

    public Medico getMedico() {
        return medico;
    }

    public LocalDate getData() {
        return data;
    }

    public Queue<Paciente> getPacientes() {
        return new ArrayDeque<>(pacientes);
    }
}