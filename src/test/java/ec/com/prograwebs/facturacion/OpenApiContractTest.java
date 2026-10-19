package ec.com.prograwebs.facturacion;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OpenApiContractTest extends ErpIntegrationSupport {
    @Test void unrelatedRequestsHaveDistinctSchemas() throws Exception {
        var api=json.readTree(mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString());
        var schemas=api.path("components").path("schemas");
        assertTrue(schemas.path("CustomerAddressRequest").path("properties").has("countryCode"));
        assertFalse(schemas.path("CustomerAddressRequest").path("properties").has("identificationType"));
        assertTrue(schemas.path("SupplierRequest").path("properties").has("identificationType"));
        assertEquals(1,schemas.path("InvitationRequest").path("properties").size());
        assertTrue(schemas.path("ProductReportRow").path("properties").has("quantity"));
        assertFalse(schemas.path("ProductReportRow").path("properties").has("categoryId"));
        assertTrue(schemas.path("Product").path("properties").has("categoryId"));
        assertTrue(schemas.path("TaxReportRow").path("properties").has("amount"));
        assertTrue(schemas.path("PartyReportRow").path("properties").has("balance"));
        assertFalse(schemas.path("Stock").path("properties").has("warehouseId"));
        assertTrue(schemas.path("StockReportRow").path("properties").has("warehouseId"));
        assertEquals("#/components/schemas/InvitationRequest",api.path("paths")
            .path("/api/v1/companies/{company}/invitations").path("post").path("requestBody")
            .path("content").path("application/json").path("schema").path("$ref").asText());
    }
}
