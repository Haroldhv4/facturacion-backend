package ec.com.prograwebs.facturacion.sri.domain;

/**
 * Diagnostic code only. Never include a certificate subject, alias, filename,
 * original exception, password, PKCS12 data or private key in this exception.
 */
public final class CertificateValidationException extends IllegalArgumentException {
    public enum Phase {
        PKCS12_OPEN,
        SIGNING_KEY,
        CERTIFICATE_VALIDITY,
        CERTIFICATE_CHAIN,
        KEY_ALGORITHM,
        XML_SIGNATURE,
        SIGNATURE_SELF_CHECK
    }

    private final Phase phase;

    public CertificateValidationException(Phase phase) {
        super("Signing certificate could not be validated");
        this.phase = phase;
    }

    public Phase phase() {
        return phase;
    }
}
