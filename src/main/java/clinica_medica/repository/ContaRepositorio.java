package clinica_medica.repository;
import java.time.LocalDate;
import java.util.List;
import clinica_medica.model.Conta;

public interface ContaRepositorio{
   void salvar(Conta conta);
   List<Conta> listarPorPaciente(String cpfPaciente);
   boolean existeParaConsulta(String cpfMedico, String cpfPaciente, LocalDate data);
}
