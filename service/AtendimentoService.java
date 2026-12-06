package clinica_medica.service;
import clinica_medica.exceptions.AcessoNegadoException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.model.RegistroClinico;
import clinica_medica.repository.RegistroClinicoRepositorio;

public class AtendimentoService{
    private final ContaService contaService;
    private final RegistroClinicoRepositorio registroRepositorio; 

    public AtendimentoService(ContaService contaService){
        this(contaService, null);
    }

    public AtendimentoService(ContaService contaService, RegistroClinicoRepositorio registroRepositorio){
        this.contaService = contaService;
        this.registroRepositorio = registroRepositorio;
    }

    public void realizarConsulta(Medico medico, Consulta consulta, String sintomas, String diagnostico, String tratamento, String medicamentos, String exames, String observacoes) {
        if (medico == null || consulta == null){
            throw new DadosInvalidosException("Médico ou consulta não informado!");
        }
        if (!consulta.getMedico().getCPF().equals(medico.getCPF())){
            throw new AcessoNegadoException("Somente o médico responsável pode realizar esta consulta!");
        }

        consulta.realizarConsulta(sintomas, diagnostico, tratamento, medicamentos, exames, observacoes);
        consulta.getPaciente().getProntuario().adicionarConsulta(consulta);
        if (registroRepositorio != null){
            registroRepositorio.salvar(RegistroClinico.de(consulta));
        }
        contaService.gerarContaSeNecessario(consulta);
    }
}