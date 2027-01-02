package um.tesoreria.gateway.config;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Set;

/**
 * Cliente de permisos efectivos del gateway. Se usa para las rutas de core que
 * pertenecen al módulo Guaraní y no tienen Resource Server propio.
 */
@Component
public class GatewayPermisosClient {

    private final WebClient webClient;
    private final AsyncCache<Long, Set<String>> cache;

    public GatewayPermisosClient(
            @Value("${app.core.base-url:http://tesoreria-core-service:8092/api/tesoreria/core}")
            String coreBaseUrl) {
        this.webClient = WebClient.builder().baseUrl(coreBaseUrl).build();
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofSeconds(60))
                .maximumSize(10_000)
                .buildAsync();
    }

    public Mono<Set<String>> getPermisos(Long userId, String token) {
        return Mono.fromFuture(cache.get(userId, (id, executor) -> fetch(id, token).toFuture()));
    }

    private Mono<Set<String>> fetch(Long userId, String token) {
        return webClient.get()
                .uri("/permisoEfectivo/usuario/{userId}", userId)
                .headers(headers -> {
                    if (token != null && !token.isBlank()) {
                        headers.setBearerAuth(token);
                    }
                })
                .retrieve()
                .bodyToMono(PermisoEfectivoResponse.class)
                .map(response -> response == null || response.permisos() == null
                        ? Set.<String>of()
                        : Set.copyOf(response.permisos()))
                .defaultIfEmpty(Set.of())
                .onErrorMap(error -> new org.springframework.security.access.AccessDeniedException(
                        "No se pudieron resolver los permisos del usuario", error));
    }

    public record PermisoEfectivoResponse(Long userId, java.util.List<String> permisos) {
    }
}
