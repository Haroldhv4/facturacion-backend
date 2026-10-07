package ec.com.prograwebs.facturacion.commercial.domain;
import java.math.*;
import java.time.LocalDate;
import java.util.*;
import ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.Tax;
import ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.*;
import ec.com.prograwebs.facturacion.common.exception.ConflictException;
public final class Amounts {
 private Amounts(){}
 public static BigDecimal money(BigDecimal value){return value.setScale(2,RoundingMode.HALF_UP);}
 public static Line line(UUID product,String sku,String description,String kind,BigDecimal quantity,BigDecimal price,BigDecimal discount,List<Tax> rates,LocalDate date){
  if(quantity.signum()<=0||price.signum()<0||discount.signum()<0)throw new IllegalArgumentException("Invalid line amounts");
  BigDecimal gross=money(quantity.multiply(price));if(discount.compareTo(gross)>0)throw new IllegalArgumentException("Discount exceeds gross");
  BigDecimal net=money(gross.subtract(discount));var taxes=new ArrayList<TaxAmount>();
  for(Tax rate:rates){if(date.isBefore(rate.validFrom())||(rate.validTo()!=null&&date.isAfter(rate.validTo())))throw new ConflictException("Tax rate outside validity");
   taxes.add(new TaxAmount(rate.sriTaxCode(),rate.sriPercentageCode(),rate.rate(),net,money(net.multiply(rate.rate()).movePointLeft(2))));}
  BigDecimal tax=taxes.stream().map(TaxAmount::amount).reduce(new BigDecimal("0.00"),BigDecimal::add);
  return new Line(UUID.randomUUID(),product,sku,description,kind,quantity,price,discount,net,tax,net.add(tax),taxes,BigDecimal.ZERO);
 }
}
