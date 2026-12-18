package clinica_medica.exceptions;

public class PersistenciaException extends RuntimeException {
    public PersistenciaException(String mensagem) {
        super(mensagem);
    }
}