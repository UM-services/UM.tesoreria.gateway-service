package um.tesoreria.gateway.config;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * PEP de las escrituras de asociaciones Guaraní/Tesium que viven en core.
 *
 * <p>El Resource Server de Guaraní protege su propio servicio; este filtro
 * cubre el endpoint de core que administra el vínculo sede Guaraní ↔ sede
 * Tesium (GET queda autenticado; POST/PUT/DELETE exigen
 * {@code guarani.ubicaciones.administrar}).</p>
 */
@Component
public class GuaraniUbicacionPermissionFilter implements GlobalFilter, Ordered {

    private static final String PREFIX = "/api/tesoreria/core/guaraniUbicacion";
    private static final String PERMISO = "guarani.ubicaciones.administrar";

    private final GatewayPermisosClient permisosClient;

    public GuaraniUbicacionPermissionFilter(GatewayPermisosClient permisosClient) {
        this.permisosClient = permisosClient;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (!path.startsWith(PREFIX)) {
            return chain.filter(exchange);
        }
        HttpMethod method = exchange.getRequest().getMethod();
        if (method == null || method == HttpMethod.GET || method == HttpMethod.OPTIONS
                || method == HttpMethod.HEAD) {
            return chain.filter(exchange);
        }
        return ReactiveSecurityContextHolder.getContext()
                .map(context -> context.getAuthentication())
                .cast(JwtAuthenticationToken.class)
                .flatMap(authentication -> permisosClient
                        .getPermisos(Long.valueOf(authentication.getToken().getSubject()),
                                authentication.getToken().getTokenValue())
                        .flatMap(permisos -> permisos.contains(PERMISO)
                                ? chain.filter(exchange)
                                : forbidden(exchange)))
                .onErrorResume(error -> forbidden(exchange))
                .switchIfEmpty(forbidden(exchange));
    }

    private Mono<Void> forbidden(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
