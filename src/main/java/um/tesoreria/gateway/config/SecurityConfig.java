package um.tesoreria.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;

/**
 * Autenticación JWT en el gateway.
 *
 * <p>Sólo exige identidad en las rutas del módulo Guaraní (servicio propio y
 * asociaciones Guaraní/Tesium de core). El Resource Server se limita a esas
 * rutas mediante un {@link SecurityWebFilterChain} con matcher propio: el resto
 * de las rutas no pasa por el decoder JWT y conserva su Authorization header
 * intacto (por ejemplo el token HMAC propio de Haberes, que no lo entiende el
 * JWKS de tesorería).</p>
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String[] RUTAS_PROTEGIDAS = {
            "/api/tesoreria/guarani/**",
            "/api/tesoreria/core/guaraniUbicacion",
            "/api/tesoreria/core/guaraniUbicacion/**",
            "/actuator/**"
    };

    @Bean
    @Order(1)
    public SecurityWebFilterChain rutasProtegidasSecurityWebFilterChain(ServerHttpSecurity http) {
        return http
                .securityMatcher(ServerWebExchangeMatchers.pathMatchers(RUTAS_PROTEGIDAS))
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .cors(Customizer.withDefaults())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .pathMatchers("/actuator/**").authenticated()
                        .pathMatchers("/api/tesoreria/guarani/**",
                                "/api/tesoreria/core/guaraniUbicacion",
                                "/api/tesoreria/core/guaraniUbicacion/**").authenticated()
                        .anyExchange().permitAll())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .build();
    }

    @Bean
    @Order(2)
    public SecurityWebFilterChain rutasPublicasSecurityWebFilterChain(ServerHttpSecurity http) {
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
            @Value("${app.security.issuer:tesoreria-core}") String issuer) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }
}
