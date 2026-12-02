package co.edu.uts.aerocontrol.exception;

/** Se lanza cuando no hay sesión válida; GlobalModelAdvice la convierte en una redirección. */
public class SesionInvalidaException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private final String destino;

    public SesionInvalidaException(String destino) {
        super(destino);
        this.destino = destino;
    }

    public String getDestino() {
        return destino;
    }
}
