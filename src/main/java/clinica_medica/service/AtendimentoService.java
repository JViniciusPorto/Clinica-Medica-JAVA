package clinica_medica.service;

import clinica_medica.exceptions.AcessoNegadoException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.repository.ConsultaRepository;

public class AtendimentoService {
    private final ConsultaRepository consultas;
    private final ContaService contaService;

    public AtendimentoService(ConsultaRepository consultas, ContaService contaService) {
        this.consultas = consultas;
        this.contaService = contaService;
    }

    public void realizarConsulta(Medico medico, Consulta consulta, String sintomas, String diagnostico, String tratamento, String medicamentos, String exames, String observacoes) {
        if (medico == null || consulta == null){
            throw new DadosInvalidosException("Médico ou consulta não informado!");
        }
        if (!consulta.getMedico().getCPF().equals(medico.getCPF())){
            throw new AcessoNegadoException("Somente o médico responsável pode realizar esta consulta!");
        }
        consulta.realizarConsulta(sintomas, diagnostico, tratamento, medicamentos, exames, observacoes);
        consultas.salvar(consulta);                       
        contaService.gerarContaSeNecessario(consulta);    
    }
}