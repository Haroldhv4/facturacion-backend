package ec.com.prograwebs.facturacion.security;

import ec.com.prograwebs.facturacion.common.api.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class ApiSecurityErrors {
    private final ObjectMapper mapper;
    public ApiSecurityErrors(ObjectMapper mapper) { this.mapper=mapper; }
    public void write(HttpServletRequest request,HttpServletResponse response,int code) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json");
        mapper.writeValue(response.getOutputStream(),new ApiError(OffsetDateTime.now(ZoneOffset.UTC),code,
            HttpStatus.valueOf(code).getReasonPhrase(),code==401?"Authentication required":"Insufficient permission",
            request.getRequestURI(),null));
    }
}
