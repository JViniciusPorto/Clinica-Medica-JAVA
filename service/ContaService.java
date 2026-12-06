package clinica_medica.service;
import java.util.List;
import java.util.Optional;
import clinica_medica.exceptions.AcessoNegadoException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.Consulta;
import clinica_medica.model.Conta;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.repository.ContaRepositorio;

public class ContaService {
    private final ContaRepositorio repositorio;

    public ContaService(ContaRepositorio repositorio){
        this.repositorio = repositorio;
    }

    public Optional<Conta> gerarContaSeNecessario(Consulta consulta){
        if (consulta == null) {
            throw new DadosInvalidosException("Consulta não informada!");
        }
        Paciente paciente = consulta.getPaciente();
        if (paciente.getPlanoSaude() != PlanoSaude.NAO_TENHO){
            return Optional.empty();
        }
        if (repositorio.existeParaConsulta(consulta.getMedico().getCPF(), paciente.getCPF(), consulta.getData())){
            throw new DadosInvalidosException("Já existe conta para esta consulta!");
        }
        Conta conta = new Conta(paciente, consulta);
        repositorio.salvar(conta);
        return Optional.of(conta);
    }

    public List<Conta> listarContas(Paciente paciente){
        return repositorio.listarPorPaciente(paciente.getCPF());
    }

    public void pagar(Paciente solicitante, Conta conta){
        if (solicitante == null || conta == null) {
         throw new DadosInvalidosException("Paciente ou conta não informados!");
        }
        if (!conta.getPaciente().getCPF().equals(solicitante.getCPF())){
         throw new AcessoNegadoException("Você só pode pagar as suas próprias contas!");
        }
        conta.pagar();
        repositorio.salvar(conta);
    }
}