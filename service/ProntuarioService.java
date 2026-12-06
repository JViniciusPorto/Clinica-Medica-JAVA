package clinica_medica.service;
import java.util.List;
import clinica_medica.exceptions.AcessoNegadoException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.RegistroClinico;
import clinica_medica.model.Usuario;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.repository.ConsultaRepositorio;

public class ProntuarioService {
    private final ConsultaRepositorio consultas;

    public ProntuarioService(ConsultaRepositorio consultas){
        this.consultas = consultas;
    }
    public List<RegistroClinico> consultar(Usuario solicitante, Paciente paciente){
        if (solicitante == null || paciente == null){
         throw new DadosInvalidosException("Solicitante ou paciente não informado!");
        }
        if (!autorizado(solicitante, paciente)){
         throw new AcessoNegadoException("Você não tem permissão para acessar este prontuário!");
        }
        return paciente.getProntuario().getRegistros();
    }

    private boolean autorizado(Usuario solicitante, Paciente paciente){
        if (solicitante instanceof Paciente){
            return solicitante.getCPF().equals(paciente.getCPF());
        }
        if (solicitante instanceof Medico){
            return consultas.listarTodas().stream().anyMatch(c -> c.getEstado() != EstadoConsulta.CANCELADA && c.getMedico().getCPF().equals(solicitante.getCPF()) && c.getPaciente().getCPF().equals(paciente.getCPF()));
        }
        return false;
    }
}