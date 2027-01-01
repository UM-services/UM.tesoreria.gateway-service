package um.tesoreria.gateway.config;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Elimina headers de identidad/credenciales internas enviados por el cliente antes de
 * reenviar al servicio. Excepción: en la ruta de UM Hub se conserva {@code X-API-Key}
 * porque es el mecanismo de autenticación del contrato externo (lo valida el servicio).
 */
@Component
public class RequestSanitizationFilter implements GlobalFilter, Ordered {

    private static final List<String> HEADERS_SIEMPRE_PROHIBIDOS = List.of(
            "X-User-Id", "X-Usuario-Id", "X-Usuario-Login", "X-Internal-Token"
    );
    private static final String UM_HUB_PREFIX = "/api/tesoreria/umhub/";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        ServerHttpRequest.Builder builder = exchange.getRequest().mutate();
        builder.headers(headers -> {
            HEADERS_SIEMPRE_PROHIBIDOS.forEach(name -> removeIgnoreCase(headers, name));
            if (!path.startsWith(UM_HUB_PREFIX)) {
                removeIgnoreCase(headers, "X-API-Key");
            }
        });
        return chain.filter(exchange.mutate().request(builder.build()).build());
    }

    private void removeIgnoreCase(HttpHeaders headers, String name) {
        List<String> matching = headers.headerNames().stream()
                .filter(key -> key.equalsIgnoreCase(name))
                .toList();
        matching.forEach(headers::remove);
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
