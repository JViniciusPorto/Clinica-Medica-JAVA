package clinica_medica.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.enums.EstadoConsulta;

public class Agenda {

    private final Medico medico;
    private final LocalDate data;
    private final List<Consulta> consultas;

    public Agenda(Medico medico, LocalDate data) {
        if (medico == null) {
            throw new DadosInvalidosException("Médico não informado!");
        }

        if (data == null) {
            throw new DadosInvalidosException("Data não informada!");
        }

        this.medico = medico;
        this.data = data;
        this.consultas = new ArrayList<>();
    }

    public boolean temVaga() {
        return vagasDisponiveis() > 0;
    }

    public int vagasDisponiveis() {
        int limite = medico.getEspecialidade().limiteConsultas();

        int ocupadas = (int) consultas.stream()
                .filter(c -> c.getEstado() == EstadoConsulta.AGENDADA)
                .count();

        return Math.max(0, limite - ocupadas);
    }

    public void adicionarConsulta(Consulta consulta) {
        if (consulta == null) {
            throw new DadosInvalidosException("Consulta não informada!");
        }

        if (!consulta.getMedico().getCPF().equals(medico.getCPF())) {
            throw new DadosInvalidosException(
                    "A consulta pertence a outro médico!");
        }

        if (!consulta.getData().equals(data)) {
            throw new DadosInvalidosException(
                    "A consulta pertence a outra data!");
        }

        if (consulta.getEstado() != EstadoConsulta.AGENDADA) {
            throw new DadosInvalidosException(
                    "Somente consultas agendadas ocupam a agenda!");
        }

        if (!temVaga()) {
            throw new DadosInvalidosException(
                    "A agenda deste médico está lotada!");
        }

        consultas.add(consulta);
    }

    public Medico getMedico() {
        return medico;
    }

    public LocalDate getData() {
        return data;
    }

    public List<Consulta> getConsultas() {
        return List.copyOf(consultas);
    }
}