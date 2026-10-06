package ec.com.prograwebs.facturacion.common.exception;

public class TooManyAttemptsException extends RuntimeException {
    public TooManyAttemptsException() { super("Too many attempts; retry later"); }
}
