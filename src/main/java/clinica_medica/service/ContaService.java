package clinica_medica.service;
import java.util.List;
import java.util.Optional;
import clinica_medica.exceptions.AcessoNegadoException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.Consulta;
import clinica_medica.model.Conta;
import clinica_medica.model.Paciente;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.enums.SituacaoPagamento;
import clinica_medica.repository.ContaRepositorio;

public class ContaService{
    private final ContaRepositorio repositorio;

    public ContaService(ContaRepositorio repositorio){
        this.repositorio = repositorio;
    }

    public Optional<Conta> gerarContaSeNecessario(Consulta consulta){
        if (consulta == null){
            throw new DadosInvalidosException("Consulta não informada!");
        }
        Paciente paciente = consulta.getPaciente();
        // Vale o plano registrado no atendimento; se ainda não houver, o plano atual do paciente.
        PlanoSaude plano = consulta.getPlanoSaudeAtendimento() != null
                ? consulta.getPlanoSaudeAtendimento()
                : paciente.getPlanoSaude();
        if (plano != PlanoSaude.NAO_TENHO){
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
        if (paciente == null){
            throw new DadosInvalidosException("Paciente não informado!");
        }
        return repositorio.listarPorPaciente(paciente.getCPF());
    }

    public List<Conta> listarPorSituacao(Paciente paciente, SituacaoPagamento situacao){
        if (situacao == null){
            throw new DadosInvalidosException("Situação não informada!");
        }
        return listarContas(paciente).stream().filter(c -> c.getSituacao() == situacao).toList();
    }

    public void pagar(Paciente solicitante, Conta conta) {
        if (solicitante == null || conta == null) {
            throw new DadosInvalidosException("Paciente ou conta não informados!");
        }
        if (!conta.getPaciente().getCPF().equals(solicitante.getCPF())) {
            throw new AcessoNegadoException("Você só pode pagar as suas próprias contas!");
        }
        conta.pagar();
        try {
            repositorio.salvar(conta);
        } catch (RuntimeException e) {
            conta.desfazerPagamento(); 
            throw e;
        }
    }
}