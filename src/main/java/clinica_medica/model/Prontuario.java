package clinica_medica.model;
import java.util.ArrayList;
import java.util.List;
import clinica_medica.exceptions.DadosInvalidosException;

public class Prontuario{
    private final List<RegistroClinico> registros;

    public Prontuario() {
        registros = new ArrayList<>();
    }

    public void adicionarConsulta(Consulta consulta){
        adicionarRegistro(RegistroClinico.de(consulta));
    }

    public void adicionarRegistro(RegistroClinico registro){
        if (registro == null) {
           throw new DadosInvalidosException("O registro não pode estar vazio!");
        }
        if (registros.contains(registro)) {
           throw new DadosInvalidosException("Essa consulta já foi adicionada ao prontuário!");
        }
        registros.add(registro);
    }

    public List<RegistroClinico> getRegistros(){
        return List.copyOf(registros);
    }

    
}