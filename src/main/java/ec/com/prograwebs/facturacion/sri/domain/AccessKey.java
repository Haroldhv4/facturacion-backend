package ec.com.prograwebs.facturacion.sri.domain;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** SRI ficha técnica 2.34, section 5: 48 digits plus modulo-11 check digit. */
public final class AccessKey {
 private AccessKey() {}
 public static String invoice(LocalDate date,String ruc,int environment,String establishment,String point,long sequence,String numericCode){
  if(date==null||!ruc.matches("[0-9]{13}")||environment<1||environment>2||!establishment.matches("[0-9]{3}")||!point.matches("[0-9]{3}")||sequence<1||sequence>999999999L||!numericCode.matches("[0-9]{8}"))throw new IllegalArgumentException("Invalid access key components");
  String base=date.format(DateTimeFormatter.ofPattern("ddMMyyyy"))+"01"+ruc+environment+establishment+point+String.format(java.util.Locale.ROOT,"%09d",sequence)+numericCode+"1";
  return base+digit(base);
 }
 public static int digit(String base){
  if(!base.matches("[0-9]{48}"))throw new IllegalArgumentException("Expected 48 digits");
  int sum=0,weight=2;
  for(int i=47;i>=0;i--){sum+=(base.charAt(i)-'0')*weight;weight=weight==7?2:weight+1;}
  int result=11-sum%11;return result==11?0:result==10?1:result;
 }
}
