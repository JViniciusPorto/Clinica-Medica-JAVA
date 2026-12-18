package clinica_medica.repository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import clinica_medica.model.Conta;

public class ContaRepositorioMemoria implements ContaRepositorio {
    private final List<Conta> contas = new ArrayList<>();

    @Override
    public void salvar(Conta conta){
        if (!contas.contains(conta)){
            contas.add(conta);
        }
    }

    @Override
    public List<Conta> listarPorPaciente(String cpfPaciente){
        return contas.stream().filter(c -> c.getPaciente().getCPF().equals(cpfPaciente)).toList();
    }

    @Override
    public boolean existeParaConsulta(String cpfMedico, String cpfPaciente, LocalDate data){
        return contas.stream().anyMatch(c -> c.getConsulta().getMedico().getCPF().equals(cpfMedico) && c.getPaciente().getCPF().equals(cpfPaciente) && c.getConsulta().getData().equals(data));
    }
}