package um.tesoreria.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Seguridad del gateway.
 *
 * <p><b>Rutas de Tesorería</b> ({@code /api/tesoreria/**}, {@code /api/afipws/**},
 * {@code /api/chequera/backend/**}): Resource Server JWT obligatorio, con allowlist
 * explícita para login/JWKS/refresh/logout, webhook de Mercado Pago (firmado por la
 * aplicación) y UM Hub (contrato externo con {@code X-API-Key} validado por el
 * servicio). <b>Actuator</b>: sólo health/readiness/liveness público; el resto exige
 * JWT. <b>Rutas de Haberes</b> y cualquier otra: se mantienen con la política actual
 * (permitAll) para no acoplar dos sistemas distintos.</p>
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String[] RUTAS_TESORERIA = {
            "/api/tesoreria/**",
            "/api/afipws/**",
            "/api/chequera/backend/**"
    };

    private static final String[] RUTAS_PUBLICAS_TESORERIA = {
            "/api/tesoreria/core/auth/login",
            "/api/tesoreria/core/auth/jwks",
            "/api/tesoreria/core/auth/refresh",
            "/api/tesoreria/core/auth/logout",
            "/api/tesoreria/mercadopago/payment/listener",
            "/api/tesoreria/umhub/**"
    };

    @Bean
    @Order(1)
    public SecurityWebFilterChain tesoreriaSecurityWebFilterChain(ServerHttpSecurity http) {
        return http
                .securityMatcher(ServerWebExchangeMatchers.pathMatchers(RUTAS_TESORERIA))
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .cors(Customizer.withDefaults())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(RUTAS_PUBLICAS_TESORERIA).permitAll()
                        .anyExchange().authenticated())
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(unauthorized())
                        .accessDeniedHandler(forbidden()))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(unauthorized())
                        .accessDeniedHandler(forbidden()))
                .build();
    }

    @Bean
    @Order(2)
    public SecurityWebFilterChain actuatorSecurityWebFilterChain(ServerHttpSecurity http) {
        return http
                .securityMatcher(ServerWebExchangeMatchers.pathMatchers("/actuator/**"))
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .cors(Customizer.withDefaults())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .anyExchange().authenticated())
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(unauthorized())
                        .accessDeniedHandler(forbidden()))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(unauthorized())
                        .accessDeniedHandler(forbidden()))
                .build();
    }

    @Bean
    @Order(3)
    public SecurityWebFilterChain fallbackSecurityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .cors(Customizer.withDefaults())
                .authorizeExchange(exchanges -> exchanges.anyExchange().permitAll())
                .build();
    }

    @Bean
    public ReactiveJwtDecoder jwtDecoder(
            @Value("${app.security.jwk-set-uri:http://tesoreria-core-service:8092/api/tesoreria/core/auth/jwks}")
            String jwkSetUri,
            @Value("${app.security.issuer:tesoreria-core}") String issuer,
            @Value("${app.security.audience:tesoreria}") String audience) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new AudienceValidator(audience));
        decoder.setJwtValidator(validator);
        return decoder;
    }

    private ServerAuthenticationEntryPoint unauthorized() {
        return (exchange, exception) -> writeError(exchange, HttpStatus.UNAUTHORIZED,
                "Unauthorized", "Token requerido o inválido");
    }

    private ServerAccessDeniedHandler forbidden() {
        return (exchange, denied) -> writeError(exchange, HttpStatus.FORBIDDEN,
                "Forbidden", "Acceso denegado");
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status,
                                  String error, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"error\":\"" + error + "\",\"message\":\"" + message + "\"}";
        DataBuffer buffer = response.bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    /** Exige que el claim {@code aud} contenga la audiencia configurada. */
    public static class AudienceValidator implements OAuth2TokenValidator<Jwt> {
        private final String audience;

        public AudienceValidator(String audience) {
            this.audience = audience;
        }

        @Override
        public OAuth2TokenValidatorResult validate(Jwt token) {
            List<String> audiences = token.getAudience();
            if (audiences != null && audiences.contains(audience)) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "La audiencia del token no es válida", null));
        }
    }
}
