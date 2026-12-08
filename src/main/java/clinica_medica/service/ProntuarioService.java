package clinica_medica.service;
import java.util.Comparator;
import java.util.List;
import clinica_medica.exceptions.AcessoNegadoException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.Prontuario;
import clinica_medica.model.RegistroClinico;
import clinica_medica.model.Usuario;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.repository.ConsultaRepository;

public class ProntuarioService {
    private final ConsultaRepository consultas;

    public ProntuarioService(ConsultaRepository consultas){
        this.consultas = consultas;
    }

    public List<RegistroClinico> consultar(Usuario solicitante, Paciente paciente){
        if (solicitante == null || paciente == null){
            throw new DadosInvalidosException("Solicitante ou paciente não informado!");
        }
        if (!autorizado(solicitante, paciente)){
            throw new AcessoNegadoException("Você não tem permissão para acessar este prontuário!");
        }
        return montarProntuario(paciente).getRegistros();
    }

    private Prontuario montarProntuario(Paciente paciente){
        Prontuario prontuario = new Prontuario();
        consultas.listarPorPaciente(paciente.getCPF()).stream().filter(c -> c.getEstado() == EstadoConsulta.REALIZADA).sorted(Comparator.comparing(Consulta::getData)).forEach(prontuario::adicionarConsulta);
        return prontuario;
    }
    private boolean autorizado(Usuario solicitante, Paciente paciente) {
        if (solicitante instanceof Paciente) {
            return solicitante.getCPF().equals(paciente.getCPF());
        }
        if (solicitante instanceof Medico) {
            return consultas.listarPorMedico(solicitante.getCPF()).stream().anyMatch(c -> c.getEstado() != EstadoConsulta.CANCELADA && c.getPaciente().getCPF().equals(paciente.getCPF()));
        }
        return false;
    }
}