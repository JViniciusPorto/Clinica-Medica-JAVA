package clinica_medica.model;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import clinica_medica.exceptions.DadosInvalidosException;
import clinica_medica.model.enums.EstadoConsulta;

public final class RegistroClinico {
    private final String cpfMedico;
    private final String cpfPaciente;
    private final String nomeMedico;
    private final LocalDate data;
    private final String sintomas;
    private final String diagnostico;
    private final String tratamento;
    private final String medicamentos;
    private final String exames;
    private final String observacoes;
    private final BigDecimal valor;

    private RegistroClinico(Consulta c) {
        this.cpfMedico = c.getMedico().getCPF();
        this.cpfPaciente = c.getPaciente().getCPF();
        this.nomeMedico = c.getMedico().getNomeUsuario();
        this.data = c.getData();
        this.sintomas = c.getSintomas();
        this.diagnostico = c.getDiagnostico();
        this.tratamento = c.getTratamento();
        this.medicamentos = c.getMedicamentos();
        this.exames = c.getExames();
        this.observacoes = c.getObservacoes();
        this.valor = c.getValorCobrado();
    }

    private RegistroClinico(String cpfMedico, String cpfPaciente, String nomeMedico, LocalDate data, String sintomas, String diagnostico, String tratamento, String medicamentos, String exames, String observacoes, BigDecimal valor) {
        this.cpfMedico = cpfMedico;
        this.cpfPaciente = cpfPaciente;
        this.nomeMedico = nomeMedico;
        this.data = data;
        this.sintomas = sintomas;
        this.diagnostico = diagnostico;
        this.tratamento = tratamento;
        this.medicamentos = medicamentos;
        this.exames = exames;
        this.observacoes = observacoes;
        this.valor = valor;
    }

    public static RegistroClinico de(Consulta consulta){
        if (consulta == null) {
            throw new DadosInvalidosException("A consulta não pode estar vazia!");
        }
        if (consulta.getEstado() != EstadoConsulta.REALIZADA){
            throw new DadosInvalidosException("Não é possível registrar uma consulta não realizada!");
        }
        return new RegistroClinico(consulta);
    }

    public static RegistroClinico restaurar(String cpfMedico, String cpfPaciente, String nomeMedico, LocalDate data, String sintomas, String diagnostico, String tratamento, String medicamentos, String exames, String observacoes, BigDecimal valor) {
        exigirTexto(cpfMedico, "CPF do médico");
        exigirTexto(cpfPaciente, "CPF do paciente");
        exigirTexto(nomeMedico, "Nome do médico");
        exigirTexto(sintomas, "Sintomas");
        exigirTexto(diagnostico, "Diagnóstico");
        exigirTexto(tratamento, "Tratamento");
        exigirTexto(medicamentos, "Medicamentos");
        exigirTexto(exames, "Exames");
        exigirTexto(observacoes, "Observações");
        if (data == null) {
            throw new DadosInvalidosException("Data não informada no registro!");
        }
        if (valor == null || valor.compareTo(BigDecimal.ZERO) < 0) {
            throw new DadosInvalidosException("Valor inválido no registro!");
        }
        return new RegistroClinico(cpfMedico, cpfPaciente, nomeMedico, data, sintomas, diagnostico,
                tratamento, medicamentos, exames, observacoes, valor);
    }

    private static void exigirTexto(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            throw new DadosInvalidosException(campo + " não pode estar vazio no registro!");
        }
    }

    public String getCpfMedico(){ 
        return cpfMedico; 
     }
    public String getCpfPaciente(){
        return cpfPaciente;
     }
    public String getNomeMedico(){
        return nomeMedico; 
     }
    public LocalDate getData(){ 
        return data; 
     }
    public String getSintomas(){ 
        return sintomas;
     }
    public String getDiagnostico(){
        return diagnostico;
     }
    public String getTratamento(){ 
        return tratamento;
     }
    public String getMedicamentos(){ 
        return medicamentos;
     }
    public String getExames(){ 
        return exames; 
     }
    public String getObservacoes(){
        return observacoes; 
     }
    public BigDecimal getValor(){ 
        return valor;
     }

    @Override
    public boolean equals(Object o){
        if (this == o) return true;
        if (!(o instanceof RegistroClinico)) return false;
        RegistroClinico r = (RegistroClinico) o;
        return cpfMedico.equals(r.cpfMedico) && cpfPaciente.equals(r.cpfPaciente) && data.equals(r.data);
    }

    @Override
    public int hashCode(){
        return Objects.hash(cpfMedico, cpfPaciente, data);
    }



}
