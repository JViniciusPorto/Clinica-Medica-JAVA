package clinica_medica.repository;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import clinica_medica.exceptions.PersistenciaException;
import clinica_medica.model.RegistroClinico;

public class RegistroClinicoRepositorioArquivo implements RegistroClinicoRepositorio{
    private final Path arquivo;
    private final List<RegistroClinico> registros = new ArrayList<>();

    public RegistroClinicoRepositorioArquivo(Path arquivo){
        this.arquivo = arquivo;
        for (Map<String, String> b : ArquivoChaveValor.lerBlocos(arquivo)){
            registros.add(RegistroClinico.restaurar(
                ArquivoChaveValor.obrigatorio(b, "cpfMedico"),
                ArquivoChaveValor.obrigatorio(b, "cpfPaciente"),
                ArquivoChaveValor.obrigatorio(b, "nomeMedico"),
                LocalDate.parse(ArquivoChaveValor.obrigatorio(b, "data")),
                ArquivoChaveValor.obrigatorio(b, "sintomas"),
                ArquivoChaveValor.obrigatorio(b, "diagnostico"),
                ArquivoChaveValor.obrigatorio(b, "tratamento"),
                ArquivoChaveValor.obrigatorio(b, "medicamentos"),
                ArquivoChaveValor.obrigatorio(b, "exames"),
                ArquivoChaveValor.obrigatorio(b, "observacoes"),
                new BigDecimal(ArquivoChaveValor.obrigatorio(b, "valor"))));
        }
    }

    private void gravarTudo(){
        List<Map<String, String>> blocos = new ArrayList<>();
        for (RegistroClinico r : registros) {
            Map<String, String> b = new LinkedHashMap<>();
            b.put("cpfMedico", r.getCpfMedico());
            b.put("cpfPaciente", r.getCpfPaciente());
            b.put("nomeMedico", r.getNomeMedico());
            b.put("data", r.getData().toString());
            b.put("sintomas", r.getSintomas());
            b.put("diagnostico", r.getDiagnostico());
            b.put("tratamento", r.getTratamento());
            b.put("medicamentos", r.getMedicamentos());
            b.put("exames", r.getExames());
            b.put("observacoes", r.getObservacoes());
            b.put("valor", r.getValor().toPlainString());
            blocos.add(b);
        }
        ArquivoChaveValor.gravarBlocos(arquivo, blocos);
    }

    @Override
    public void salvar(RegistroClinico registro){
        boolean novo = !registros.contains(registro);
        if (novo){
            registros.add(registro);
        }
        try{
            gravarTudo();
        } catch (PersistenciaException e){
            if (novo){
                registros.remove(registro);
            }
            throw e;
        }
    }

    @Override
    public List<RegistroClinico> listarTodos(){
        return List.copyOf(registros);
    }
}