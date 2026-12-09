package clinica_medica.repository;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import clinica_medica.exceptions.PersistenciaException;
import clinica_medica.model.Consulta;
import clinica_medica.model.Conta;
import clinica_medica.model.enums.SituacaoPagamento;
public class ContaRepositorioArquivo implements ContaRepositorio {
    private final Path diretorioContas;
    private final Path arquivoContas;
    private final List<Conta> contas = new ArrayList<>();

    public ContaRepositorioArquivo(ConsultaRepository consultas) {
        this(Path.of("data"), consultas);
    }

    /** As consultas precisam já estar carregadas: cada conta é ligada à sua consulta. */
    public ContaRepositorioArquivo(Path diretorioBase, ConsultaRepository consultas) {
        this.diretorioContas = diretorioBase.resolve("contas");
        this.arquivoContas = diretorioContas.resolve("contas.txt");

        for (Map<String, String> b : ArquivoChaveValor.lerBlocos(arquivoContas)) {
            String cpfMedico = ArquivoChaveValor.obrigatorio(b, "cpfMedico");
            String cpfPaciente = ArquivoChaveValor.obrigatorio(b, "cpfPaciente");
            LocalDate data = LocalDate.parse(ArquivoChaveValor.obrigatorio(b, "dataConsulta"));
            SituacaoPagamento situacao = SituacaoPagamento.valueOf(ArquivoChaveValor.obrigatorio(b, "situacao"));
            String pagamento = b.get("dataPagamento");

            Consulta consulta = consultas.buscar(cpfMedico, cpfPaciente, data);
            if (consulta == null) {
                throw new PersistenciaException("Consulta da conta não encontrada (médico " + cpfMedico
                        + ", paciente " + cpfPaciente + ", data " + data + ")");
            }

            contas.add(Conta.restaurar(consulta.getPaciente(), consulta, situacao,
                    pagamento == null ? null : LocalDate.parse(pagamento)));
        }
    }

    private void gravarTudo() {
        List<Map<String, String>> blocos = new ArrayList<>();
        for (Conta c : contas) {
            Map<String, String> b = new LinkedHashMap<>();
            b.put("cpfMedico", c.getConsulta().getMedico().getCPF());
            b.put("cpfPaciente", c.getPaciente().getCPF());
            b.put("dataConsulta", c.getConsulta().getData().toString());
            b.put("situacao", c.getSituacao().name());
            b.put("dataPagamento", c.getDataPagamento() == null ? null : c.getDataPagamento().toString());
            blocos.add(b);
        }
        ArquivoChaveValor.gravarBlocos(arquivoContas, blocos);
    }

    @Override
    public void salvar(Conta conta) {
        boolean nova = !contas.contains(conta);
        if (nova) {
            contas.add(conta);
        }
        try {
            gravarTudo();
        } catch (PersistenciaException e) {
            if (nova) {
                contas.remove(conta); // a memória não fica à frente do arquivo
            }
            throw e;
        }
    }

    @Override
    public List<Conta> listarPorPaciente(String cpfPaciente) {
        return contas.stream().filter(c -> c.getPaciente().getCPF().equals(cpfPaciente)).toList();
    }

    @Override
    public boolean existeParaConsulta(String cpfMedico, String cpfPaciente, LocalDate data) {
        return contas.stream().anyMatch(c ->
                c.getConsulta().getMedico().getCPF().equals(cpfMedico)
                && c.getPaciente().getCPF().equals(cpfPaciente)
                && c.getConsulta().getData().equals(data));
    }
}