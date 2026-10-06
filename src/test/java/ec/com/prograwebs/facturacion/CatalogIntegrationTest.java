package ec.com.prograwebs.facturacion;
import static ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.*;
import ec.com.prograwebs.facturacion.catalog.application.CatalogService;
import ec.com.prograwebs.facturacion.common.exception.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CatalogIntegrationTest extends ErpIntegrationSupport {
    @Autowired CatalogService service;
    ProductRequest request(UUID category,UUID unit,List<UUID> taxes,long version){return new ProductRequest("SKU","Product",ProductKind.PRODUCT,category,unit,new BigDecimal("12.345678"),taxes,true,version);}
    @Test void catalogAndProductLifecycle(){
        var c=service.saveLookup(company,LookupKind.categories,null,new LookupRequest("GENERAL","General",true));
        var u=service.saveLookup(company,LookupKind.units,null,new LookupRequest("EA","Each",true));
        var tax=service.createTax(company,new TaxRequest("TEST","Test only","2","0",BigDecimal.ZERO,LocalDate.of(2020,1,1),null));
        var p=service.saveProduct(company,null,request(c.id(),u.id(),List.of(tax.id()),0));
        assertEquals("SKU",service.get(company,p.id()).sku());
        var updated=service.saveProduct(company,p.id(),request(c.id(),u.id(),List.of(tax.id()),0));
        assertEquals(1,updated.version());assertEquals(2,service.prices(company,p.id(),0,20).size());
        assertEquals(1,service.list(company,0,20,"prod").totalElements());
        assertThrows(ConflictException.class,()->service.saveProduct(company,p.id(),request(c.id(),u.id(),List.of(),0)));
        assertEquals(1,service.taxes(company,0,20).size());assertEquals(1,service.lookups(company,LookupKind.units,0,20).size());
    }
    @Test void overlappingTaxIntervalsAreRejected(){
        var r=new TaxRequest("TEST","Test","2","0",BigDecimal.ZERO,LocalDate.of(2020,1,1),LocalDate.of(2020,12,31));
        service.createTax(company,r);assertThrows(ConflictException.class,()->service.createTax(company,r));
        assertDoesNotThrow(()->service.createTax(company,new TaxRequest("TEST","Next","2","0",BigDecimal.ZERO,LocalDate.of(2021,1,1),null)));
    }
    @Test void foreignReferencesAndResourcesAreDenied() throws Exception {
        UUID external=UUID.randomUUID();db.update("INSERT INTO app.categories(id,company_id,code,name) VALUES (?,?,?,?)",external,foreign,"X","Foreign");
        var u=service.saveLookup(company,LookupKind.units,null,new LookupRequest("EA","Each",true));
        assertThrows(NotFoundException.class,()->service.saveProduct(company,null,request(external,u.id(),List.of(),0)));
        assertThrows(NotFoundException.class,()->service.list(foreign,0,20,""));
        mvc.perform(get("/api/v1/companies/"+foreign+"/catalog/products").header("Authorization",bearer)).andExpect(status().isNotFound());
    }
    @Test void invalidApiAndInsufficientPermissionAreDenied() throws Exception {
        mvc.perform(post("/api/v1/companies/"+company+"/catalog/products").header("Authorization",bearer).contentType("application/json").content("{}"))
            .andExpect(status().isBadRequest());
        db.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",actor,company);
        mvc.perform(get("/api/v1/companies/"+company+"/catalog/products").header("Authorization",bearer)).andExpect(status().isForbidden());
    }
}
