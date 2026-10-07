package ec.com.prograwebs.facturacion.sri.domain;

public record Issuer(String ruc,String legalName,String tradeName,String matrixAddress,
 String branchAddress,String establishment,String emissionPoint,boolean accountingRequired,String providerRuc) {}
