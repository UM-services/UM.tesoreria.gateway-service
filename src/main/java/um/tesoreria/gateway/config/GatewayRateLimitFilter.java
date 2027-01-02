package um.tesoreria.gateway.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Límite de tasa por minuto en el borde (ventana fija de 60 s). Ventana más estricta
 * para el login. En memoria por instancia; suficiente como primera barrera, complementa
 * los límites del servicio y el bloqueo por usuario de AuthController.
 */
@Component
public class GatewayRateLimitFilter implements GlobalFilter, Ordered {

    private static final String LOGIN_PATH = "/api/tesoreria/core/auth/login";

    @Value("${app.rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${app.rate-limit.requests-per-minute:600}")
    private int requestsPerMinute;

    @Value("${app.rate-limit.login-requests-per-minute:20}")
    private int loginRequestsPerMinute;

    private final Cache<String, AtomicInteger> counters = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(2))
            .maximumSize(100_000)
            .build();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!enabled) {
            return chain.filter(exchange);
        }
        String path = exchange.getRequest().getPath().value();
        if (!path.startsWith("/api/tesoreria/")) {
            return chain.filter(exchange);
        }
        boolean login = LOGIN_PATH.equals(path);
        int limit = login ? loginRequestsPerMinute : requestsPerMinute;
        long window = System.currentTimeMillis() / 60_000;
        String key = window + ":" + (login ? "login" : "api") + ":" + clientIp(exchange);
        int count = counters.get(key, k -> new AtomicInteger()).incrementAndGet();
        if (count > limit) {
            return tooManyRequests(exchange);
        }
        return chain.filter(exchange);
    }

    private String clientIp(ServerWebExchange exchange) {
        String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        if (exchange.getRequest().getRemoteAddress() != null
                && exchange.getRequest().getRemoteAddress().getAddress() != null) {
            return exchange.getRequest().getRemoteAddress().getAddress().getHostAddress();
        }
        return "unknown";
    }

    private Mono<Void> tooManyRequests(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().set("Retry-After", "60");
        String body = "{\"error\":\"Too Many Requests\",\"message\":\"Límite de solicitudes excedido\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -50;
    }
}
