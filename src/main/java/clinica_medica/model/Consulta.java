package clinica_medica.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

import clinica_medica.exceptions.ConsultaInvalidaException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.PlanoSaude;

public class Consulta {
    private Medico medico;
    private Paciente paciente;
    private LocalDate data;
    private EstadoConsulta estado;
    private String sintomas;
    private String diagnostico;
    private String tratamento;
    private String medicamentos;
    private String exames;
    private String observacoes;
    private BigDecimal valorCobrado;
    // Plano do paciente no momento em que a consulta foi realizada (nulo enquanto não realizada).
    private PlanoSaude planoSaudeAtendimento;

    private Avaliacao avaliacao;

    public Consulta(Medico medico, Paciente paciente, LocalDate data, BigDecimal valorCobrado) {
        this(medico, paciente, data, valorCobrado,null,null, null, null, null, null, null, false);
    }

    public Consulta(Medico medico, Paciente paciente, LocalDate data, BigDecimal valorCobrado,
        EstadoConsulta estado, String sintomas, String diagnostico, String tratamento,
        String medicamentos, String exames, String observacoes, boolean reconstruido){
        this(medico, paciente, data, valorCobrado, estado, sintomas, diagnostico, tratamento,
                medicamentos, exames, observacoes, null, reconstruido);
    }

    public Consulta(Medico medico, Paciente paciente, LocalDate data, BigDecimal valorCobrado,
        EstadoConsulta estado, String sintomas, String diagnostico, String tratamento,
        String medicamentos, String exames, String observacoes,
        PlanoSaude planoSaudeAtendimento, boolean reconstruido){
        validarMedico(medico);
        validarPaciente(paciente);
        validarValorCobrado(valorCobrado);
        if(reconstruido){
           if(data == null){
                throw new DadosInvalidosException("Data não informada!");
           }

           if(estado == null){
            throw new DadosInvalidosException("Estado de consulta não informado!");
           }

           if (estado == EstadoConsulta.REALIZADA) {
                validarDadosMedicos(sintomas, diagnostico, tratamento, medicamentos, exames, observacoes);
           } else if (sintomas != null || diagnostico != null || tratamento != null
                    || medicamentos != null || exames != null || observacoes != null) {
                throw new DadosInvalidosException(
                        "Consultas não realizadas não devem possuir dados clínicos.");
           }
           this.data = data;
           this.estado = estado;
           this.sintomas = sintomas;
           this.diagnostico = diagnostico;
           this.tratamento = tratamento;
           this.medicamentos = medicamentos;
           this.exames = exames;
           this.observacoes = observacoes;
           this.planoSaudeAtendimento = estado == EstadoConsulta.REALIZADA ? planoSaudeAtendimento : null;
        }else{
            validarData(data);
            this.data = data;
            this.estado = EstadoConsulta.AGENDADA;
        }
        this.medico = medico;
        this.paciente = paciente;
        this.valorCobrado = valorCobrado;
    }


    public Medico getMedico() {
        return medico;
    }


    public Paciente getPaciente() {
        return paciente;
    }


    public LocalDate getData() {
        return data;
    }


    public EstadoConsulta getEstado() {
        return estado;
    }


    public String getSintomas() {
        return sintomas;
    }


    public String getDiagnostico() {
        return diagnostico;
    }


    public String getTratamento() {
        return tratamento;
    }


    public String getMedicamentos() {
        return medicamentos;
    }


    public String getExames() {
        return exames;
    }


    public String getObservacoes() {
        return observacoes;
    }


    public BigDecimal getValorCobrado() {
        return valorCobrado;
    }

    /** Plano do paciente quando a consulta foi realizada; nulo se ainda não foi realizada. */
    public PlanoSaude getPlanoSaudeAtendimento() {
        return planoSaudeAtendimento;
    }

    public Avaliacao getAvaliacao() {
        return avaliacao;
    }

    public void realizarConsulta(String sintomas, String diagnostico, String tratamento, String medicamentos, String exames, String observacoes){
        validarDadosMedicos(sintomas, diagnostico, tratamento, medicamentos, exames, observacoes);

        if(estado == EstadoConsulta.AGENDADA){
            this.sintomas = sintomas;
            this.diagnostico = diagnostico;
            this.tratamento = tratamento;
            this.medicamentos = medicamentos;
            this.exames = exames;
            this.observacoes = observacoes;
            this.planoSaudeAtendimento = paciente.getPlanoSaude();
            this.estado = EstadoConsulta.REALIZADA;
        }else{
            throw new ConsultaInvalidaException("Não é possível alterar consultas canceladas ou realizadas!");
        }
    }

    /**
     * Reverte um cancelamento quando a persistência da alteração falha.
     * Não deve ser utilizado como operação normal do sistema.
     */
    public void desfazerCancelamento() {
        if (estado != EstadoConsulta.CANCELADA) {
            throw new ConsultaInvalidaException( "Somente uma consulta cancelada pode ter o cancelamento desfeito!");
        }
        estado = EstadoConsulta.AGENDADA;
    }

    public void desfazerRealizacao() {
        if (estado != EstadoConsulta.REALIZADA) {
            throw new ConsultaInvalidaException( "Somente uma consulta realizada pode ter a realização desfeita!");
        }
        sintomas = null;
        diagnostico = null;
        tratamento = null;
        medicamentos = null;
        exames = null;
        observacoes = null;
        planoSaudeAtendimento = null;
        estado = EstadoConsulta.AGENDADA;
    }

    public void cancelarConsulta(){
        if(estado == EstadoConsulta.AGENDADA){
            estado = EstadoConsulta.CANCELADA;
        }else{
            throw new ConsultaInvalidaException("Não é possível cancelar uma consulta já cancelada ou realizada!");
        }
    }

    //fazer alguns testes, pois há uma situação em que o código quebra!
    void associarAvaliacao(Avaliacao avaliacao) {
        if (avaliacao == null) {
            throw new DadosInvalidosException("Nenhuma avaliação informada!");
        }

        if (this.estado != EstadoConsulta.REALIZADA) {
            throw new ConsultaInvalidaException("A consulta ainda não foi realizada!");
        }

        if (this.avaliacao != null) {
            throw new DadosInvalidosException("Esta consulta já possui uma avaliação!");
        }

        if (!this.equals(avaliacao.getConsulta())) {
            throw new DadosInvalidosException("A avaliação não pertence a esta consulta!");
        }

        this.avaliacao = avaliacao;
    }

    void desassociarAvaliacao(Avaliacao avaliacao) {
        if (avaliacao == null || this.avaliacao != avaliacao) {
            throw new DadosInvalidosException("A avaliação informada não está associada a esta consulta.");
        }

        this.avaliacao = null;
    }

    private void validarDadosMedicos(String sintomas, String diagnostico, String tratamento, String medicamentos, String exames, String observacoes){
        if(sintomas == null || sintomas.isBlank()){
            throw new DadosInvalidosException("O campo de sintomas está vazio!");
        }
        if(diagnostico == null || diagnostico.isBlank()){
            throw new DadosInvalidosException("O campo de diagnóstico está vazio");
        }
        if(tratamento == null || tratamento.isBlank()){
            throw new DadosInvalidosException("O campo de tratamento está vazio!");
        }

        //as verificações abaixo podem ser obrigatórias ou opcionais
        //deixei como obrigatórias, pois o arquivo do trabalho exige
        //essas informações, então para caso do médico não precisar usar
        //esses campos, a service irá cuidar disso.
        if(medicamentos == null || medicamentos.isBlank()){
            throw new DadosInvalidosException("O campo de medicamentos está vazio!");
        }
        if(exames == null || exames.isBlank()){
            throw new DadosInvalidosException("O campo de exames está vazio!");
        }
        if(observacoes == null || observacoes.isBlank()){
            throw new DadosInvalidosException("O campo de observações está vazio!");
        }
    }

    private void validarMedico(Medico medico){
        if(medico == null){
            throw new DadosInvalidosException("Médico não informado!");
        }
    }

    private void validarPaciente(Paciente paciente){
        if(paciente == null){
            throw new DadosInvalidosException("Paciente não informado!");
        }
    }

    private void validarData(LocalDate data){
        if(data == null){
            throw new DadosInvalidosException("Data não informada!");
        }

        if(data.isBefore(LocalDate.now())){
            throw new DadosInvalidosException("Data inválida!");
        }
    }

    private void validarValorCobrado(BigDecimal valorCobrado){
        if(valorCobrado == null){
            throw new DadosInvalidosException("Valor não informado!");
        }

        if(valorCobrado.compareTo(BigDecimal.ZERO)<0){
            throw new DadosInvalidosException("O valor da consulta não pode ser negativo!");
        }
    }

    @Override
    public boolean equals(Object obj) {
        if(this == obj) return true;
        if(!(obj instanceof Consulta)) return false;
        Consulta consulta = (Consulta)obj;
        return this.medico.equals(consulta.getMedico()) && 
        this.paciente.getCPF().equals(consulta.getPaciente().getCPF()) && 
        this.data.equals(consulta.getData());
    }

    @Override
    public int hashCode() {
        return Objects.hash(medico.getCPF(),paciente.getCPF(),data);
    }
}