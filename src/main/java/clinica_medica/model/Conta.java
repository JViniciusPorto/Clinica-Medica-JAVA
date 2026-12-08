package clinica_medica.model;
import java.math.BigDecimal;
import java.time.LocalDate;
import clinica_medica.exceptions.ContaInvalidaException;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.SituacaoPagamento;

public class Conta{
    private final Paciente paciente;
    private final Consulta consulta;
    private final BigDecimal valor;
    private SituacaoPagamento situacao;
    private LocalDate dataPagamento;

    public Conta(Paciente paciente, Consulta consulta){
        if (paciente == null){
           throw new DadosInvalidosException("Paciente não informado!");
        }
        if (consulta == null){
           throw new DadosInvalidosException("Consulta não informada!");
        }
        if (consulta.getEstado() != EstadoConsulta.REALIZADA){
           throw new DadosInvalidosException("Só é possível gerar conta de consulta realizada!");
        }
        if (!consulta.getPaciente().getCPF().equals(paciente.getCPF())){
           throw new DadosInvalidosException("A consulta não pertence a este paciente!");
        }
        if (consulta.getValorCobrado().compareTo(BigDecimal.ZERO) <= 0){
          throw new DadosInvalidosException("O valor da conta deve ser maior que zero!");
        }
        this.paciente = paciente;
        this.consulta = consulta;
        this.valor = consulta.getValorCobrado();
        this.situacao = SituacaoPagamento.PENDENTE;

    }

    public void pagar(){
        if (situacao == SituacaoPagamento.PAGA){
           throw new ContaInvalidaException("Esta conta já foi paga!");
        }
        situacao = SituacaoPagamento.PAGA;
        dataPagamento = LocalDate.now();
    }

    public void desfazerPagamento() {
        this.situacao = SituacaoPagamento.PENDENTE;
        this.dataPagamento = null;
    }

    public boolean estaPaga(){ 
        return situacao == SituacaoPagamento.PAGA;
     }
    public Paciente getPaciente(){
         return paciente;
     }
    public Consulta getConsulta(){
         return consulta; 
     }
    public BigDecimal getValor(){ 
        return valor; 
     }
    public SituacaoPagamento getSituacao(){ 
        return situacao; 
     }
    public LocalDate getDataPagamento(){ 
        return dataPagamento;
     }

        public static Conta restaurar(Paciente paciente, Consulta consulta, SituacaoPagamento situacao, LocalDate dataPagamento) {
            if (situacao == null) {
            throw new DadosInvalidosException("Situação do pagamento não informada!");
        }
            if (situacao == SituacaoPagamento.PAGA && dataPagamento == null) {
            throw new DadosInvalidosException("Conta paga precisa ter data de pagamento!");
        }
            if (situacao == SituacaoPagamento.PENDENTE && dataPagamento != null) {
            throw new DadosInvalidosException("Conta pendente não pode ter data de pagamento!");
        }
            if (dataPagamento != null && dataPagamento.isAfter(LocalDate.now())) {
            throw new DadosInvalidosException("Data de pagamento no futuro!");
        }
        Conta conta = new Conta(paciente, consulta); // valida paciente, consulta e valor
        conta.situacao = situacao;
        conta.dataPagamento = dataPagamento;
        return conta;
    }

}