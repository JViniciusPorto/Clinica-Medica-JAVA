package clinica_medica.repository;
import java.util.List;
import clinica_medica.model.RegistroClinico;

public interface RegistroClinicoRepositorio {
    void salvar(RegistroClinico registro);
    List<RegistroClinico> listarTodos();
}