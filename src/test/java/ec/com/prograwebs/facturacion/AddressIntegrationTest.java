package ec.com.prograwebs.facturacion;
import ec.com.prograwebs.facturacion.customer.application.AddressService;
import ec.com.prograwebs.facturacion.customer.api.AddressContracts.Request;
import ec.com.prograwebs.facturacion.common.exception.*;
import org.junit.jupiter.api.Test;import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.*;
class AddressIntegrationTest extends CommercialTestSupport {
 @Autowired AddressService addresses;
 Request request(String label,long version){return new Request(label,"Test address","Quito","Pichincha","EC",null,true,version);}
 @Test void multipleAddressesAndOptimisticUpdates(){var first=addresses.save(company,customer,null,request("Billing",0));addresses.save(company,customer,null,request("Shipping",0));assertEquals(2,addresses.list(company,customer,0,20).size());assertEquals(1,addresses.save(company,customer,first.id(),request("Updated",0)).version());assertThrows(ConflictException.class,()->addresses.save(company,customer,first.id(),request("Stale",0)));}
 @Test void contextualAddressAccessEvenWhenActorOwnsBothCompanies(){var first=addresses.save(company,customer,null,request("Billing",0));db.update("INSERT INTO app.user_companies(user_id,company_id) VALUES(?,?)",actor,foreign);grants.assignAdministrator(actor,foreign);assertThrows(NotFoundException.class,()->addresses.list(foreign,customer,0,20));assertThrows(NotFoundException.class,()->addresses.save(foreign,customer,first.id(),request("Foreign",0)));}
}
