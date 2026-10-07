package ec.com.prograwebs.facturacion.sri.domain;
public interface XmlSigner { String sign(String xml,byte[] pkcs12,char[] password); }
