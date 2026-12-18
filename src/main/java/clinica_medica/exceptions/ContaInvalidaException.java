package clinica_medica.exceptions;

public class ContaInvalidaException extends RuntimeException{
    public ContaInvalidaException(String mensagem){
        super(mensagem);
    }
}