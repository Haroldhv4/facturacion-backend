package ec.com.prograwebs.facturacion.common.api;

import java.util.List;

public record PageResponse<T>(List<T> content,int page,int size,long totalElements) {
    public static void validate(int page,int size) {
        if (page<0 || page>100000 || size<1 || size>100) throw new IllegalArgumentException("Invalid pagination");
    }
}
