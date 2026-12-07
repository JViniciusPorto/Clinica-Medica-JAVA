package clinica_medica.exceptions;

public class AcessoNegadoException extends RuntimeException{
    public AcessoNegadoException(String mensagem){
        super(mensagem);
    }
}