# Changelog

Todos los cambios notables en este proyecto serán documentados en este archivo.

El formato está basado en [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
y este proyecto adhiere a [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.12.0] - 2027-01-01

### Added
- `GatewayRateLimitFilter` aplica un límite de tasa por IP y minuto sobre
  `/api/tesoreria/**` (ventana fija de 60 s): 600 solicitudes por minuto en general
  y 20 por minuto en `/api/tesoreria/core/auth/login`, configurable con
  `APP_GATEWAY_RATE_LIMIT_ENABLED`, `APP_GATEWAY_RATE_LIMIT_RPM` y
  `APP_GATEWAY_LOGIN_RATE_LIMIT_RPM`; responde `429` con `Retry-After: 60`.
- `SecurityHeadersFilter` agrega `X-Content-Type-Options: nosniff`,
  `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer` y
  `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'`; agrega
  HSTS cuando la solicitud es HTTPS y `Cache-Control: no-store` en las rutas de
  autenticación.
- `RequestSanitizationFilter` elimina `X-User-Id`, `X-Usuario-Id`,
  `X-Usuario-Login` y `X-Internal-Token` antes de reenviar, y elimina
  `X-API-Key` salvo en `/api/tesoreria/umhub/**`.

### Security
- El Resource Server JWT ahora protege `/api/tesoreria/**`, `/api/afipws/**` y
  `/api/chequera/backend/**`; quedan públicos sólo login, JWKS, refresh, logout,
  el listener de Mercado Pago y `/api/tesoreria/umhub/**`.
- El decoder valida además la audiencia del token (`APP_JWT_AUDIENCE`, por
  defecto `tesoreria`) junto con el issuer (`APP_JWT_ISSUER`, por defecto
  `tesoreria-core`), y responde `401`/`403` en JSON.
- `/actuator/**` exige JWT; sólo `/actuator/health/**` es público. La exposición
  de Actuator se limita a `health,info`, con probes habilitados y
  `show-details: never`.
- CORS se configura por entorno con `APP_CORS_ALLOWED_ORIGIN_PATTERNS`
  (separados por coma; por defecto sólo `localhost`/`127.0.0.1` en HTTP y
  HTTPS) y se restringe la lista de headers permitidos.

### Changed
- El locator de service discovery de Spring Cloud Gateway queda deshabilitado:
  sólo se enrutan las rutas explícitas.
- `GatewayPermisosClient` reduce la caché de permisos de 2 minutos a 60 segundos.
- La ruta `/api/tesoreria/compras/**` deja de inyectar `X-API-Key` y la ruta UI de
  `haberes-report-service` usa `disabled` como valor por defecto de
  `HABERES_REPORT_API_KEY`.
- El nivel de logging por defecto pasa a `info` (`APP_LOGGING`) y Swagger/OpenAPI
  queda deshabilitado salvo `APP_SWAGGER_ENABLED=true`.
- Diagrama nuevo `docs/diagrams/seguridad-gateway.mmd` y su contenedor en el
  visor generado por `.github/workflows/generate-docs.yml`.

### Technical
- Java 25, Spring Boot 4.2.0, Spring Cloud 2026.0.0

## [0.11.3] - 2026-12-28

### Changed
- El `Dockerfile` ahora define una imagen solo de runtime: el JAR se compila fuera de Docker y se copia desde
  `target/um.tesoreria.gateway-service.jar` con el usuario no privilegiado `appuser`. Se elimina la etapa Maven
  interna y `apk add curl` usa `--no-cache`.
- Los workflows `maven.yml`, `deploy-develop.yml` y `deploy-staging.yml` publican el JAR desde el job de
  verificación con `actions/upload-artifact@v7` y lo descargan en el job de construcción de imagen con
  `actions/download-artifact@v8`. En `maven.yml`, `build-image` ahora depende de `build-and-analyze`.
- Agregado `.dockerignore` para acotar el contexto de Docker (excluye código fuente, documentación y metadatos;
  conserva `target/um.tesoreria.gateway-service.jar`).

### Technical
- Java 25, Spring Boot 4.2.0, Spring Cloud 2026.0.0

## [0.11.2] - 2026-12-15

### Fixed
- El Resource Server JWT ahora se limita a las rutas protegidas mediante un
  `SecurityWebFilterChain` con matcher propio (`/api/tesoreria/guarani/**`,
  `/api/tesoreria/core/guaraniUbicacion/**` y `/actuator/**`). El resto de las
  rutas no pasa por el decoder JWT y conserva su header `Authorization` intacto
  (por ejemplo, el token HMAC propio de Haberes).

### Changed
- Actualizado `actions/upload-pages-artifact` de v3 a v5 en
  `.github/workflows/generate-docs.yml`.

### Technical
- Java 25, Spring Boot 4.2.0, Spring Cloud 2026.0.0

## [0.11.1] - 2026-12-14

### Changed
- Actualizado Spring Boot a 4.2.0 (desde 4.1.2)
- Actualizado Spring Cloud a 2026.0.0 (desde 2025.1.4)
- Actualizado JaCoCo Maven Plugin a 0.8.16 (desde 0.8.15)

### Tests
- `GatewayServiceApplicationTests` desactiva Consul, el service discovery y el discovery locator
  (`spring.cloud.consul.enabled`, `spring.cloud.discovery.enabled`,
  `spring.cloud.gateway.server.webflux.discovery.locator.enabled`) para que `contextLoads` no
  dependa de infraestructura externa.

### Technical
- Java 25, Spring Boot 4.2.0, Spring Cloud 2026.0.0

## [0.11.0] - 2026-12-12

### Added
- Autenticación JWT en el gateway con `spring-boot-starter-security` y
  `spring-boot-starter-oauth2-resource-server`. `SecurityConfig` valida el JWT contra el JWKS de
  `tesoreria-core-service` (`app.security.jwk-set-uri`) y el issuer `tesoreria-core`, y exige
  identidad en `/api/tesoreria/guarani/**`, `/api/tesoreria/core/guaraniUbicacion/**` y
  `/actuator/**`. El resto de las rutas conserva el comportamiento anónimo previo.
- `GuaraniUbicacionPermissionFilter`: PEP para las operaciones distintas de `GET`/`HEAD`/`OPTIONS`
  sobre `/api/tesoreria/core/guaraniUbicacion/**`, que exige el permiso
  `guarani.ubicaciones.administrar` y responde `403` cuando falta (falla cerrado).
- `GatewayPermisosClient`: resuelve los permisos efectivos contra
  `/permisoEfectivo/usuario/{userId}` de `tesoreria-core-service`, con caché Caffeine
  (2 minutos de vigencia, 10 000 entradas).

### Security
- `/actuator/health` y `/actuator/health/**` quedan públicos; el resto de los endpoints de
  Actuator requiere autenticación.
- Nuevas variables `APP_JWT_JWK_SET_URI` (por defecto
  `http://tesoreria-core-service:8092/api/tesoreria/core/auth/jwks`) y `APP_CORE_BASE_URL`
  (por defecto `http://tesoreria-core-service:8092/api/tesoreria/core`).

### Technical
- Java 25, Spring Boot 4.1.2, Spring Cloud 2025.1.4

## [0.10.0] - 2026-10-27

### Added
- Ruta `tesoreria-auditoria-service` (`/api/tesoreria/auditoria/**` → `lb://tesoreria-auditoria-service`)
  en la configuración del gateway. Se declara después de la ruta de `tesoreria-guarani` y
  no aplica filtros ni cabeceras adicionales.

### Technical
- Java 25, Spring Boot 4.1.2, Spring Cloud 2025.1.4

## [0.9.0] - 2026-10-26

### Added
- Ruta `haberes-auditoria-service` (`/api/haberes/auditoria/**` → `lb://haberes-auditoria-service`)
  en la configuración del gateway. Se declara después de la ruta genérica de `haberes-report` y
  no aplica filtros ni cabeceras adicionales.

### Technical
- Java 25, Spring Boot 4.1.2, Spring Cloud 2025.1.4

## [0.8.0] - 2026-10-25

### Added
- Ruta `haberes-report-ui-service` (`/api/haberes/report/ui/**`) que inyecta
  `X-API-Key` con `SetRequestHeader` (el navegador no conoce la clave). Se declara antes de la
  ruta genérica de `haberes-report` y no altera el namespace legacy que consume `bonos.vb6`.

### Technical
- Variable `HABERES_REPORT_API_KEY` (default `default-secret-key`), compartida con
  `APP_API_KEY` de `haberes-report-service` en el compose.
- Java 25, Spring Boot 4.1.2, Spring Cloud 2025.1.4

## [0.7.0] - 2026-10-23

### Removed
- Eliminada la ruta `haberes-novedades-proxy` (`/api/haberes/novedades/proxy/**` → `lb://haberes-novedades-proxy`) de la configuración del gateway

### Changed
- Actualizado Spring Boot a 4.1.2 (desde 4.1.1)
- Actualizado Spring Cloud a 2025.1.4 (desde 2025.1.3)
- Actualizado JaCoCo Maven Plugin a 0.8.15 (desde 0.8.13)

### Technical
- Java 25, Spring Boot 4.1.2, Spring Cloud 2025.1.4

## [0.6.1] - 2026-10-21

### Changed
- El descubrimiento vía Consul ahora rutea únicamente a instancias con checks en estado `passing` (`query-passing: true`), descartando registros muertos
- El health check registrado usa `/actuator/health/readiness` (sin dependencias) y poda la instancia si permanece crítica durante `5m` (`health-check-critical-timeout`)

### Technical
- Java 25, Spring Boot 4.1.1, Spring Cloud 2025.1.3

## [0.6.0] - 2026-10-19

### Changed
- The staging deployment workflow now deploys to both `staging` and `staging-new` environments through a matrix, using the self-hosted runner labeled for each environment (`fail-fast: false`)

### Technical
- Java 25, Spring Boot 4.1.1, Spring Cloud 2025.1.3

## [0.5.0] - 2026-10-07

### Added
- Added new service route for `tesoreria-compras-service` (`/api/tesoreria/compras/**` → `lb://tesoreria-compras-service`)

### Changed
- Normalized Maven coordinates to `tesoreria:gateway-service` (groupId, artifactId and name); the build `finalName` (`um.tesoreria.gateway-service`) is preserved

### Security
- The gateway now injects the `X-API-Key` header for the `tesoreria-compras-service` route via `SetRequestHeader`, configurable through `COMPRAS_API_KEY`

### Technical
- Java 25, Spring Boot 4.1.1, Spring Cloud 2025.1.3

## [0.4.2] - 2026-08-25

### Fixed
- Corregida sintaxis de patrones CORS para redes `10.147.20.*` y `172.16.201.*` (formato HTTP y HTTPS)

### Technical
- Java 25, Spring Boot 4.1.1, Spring Cloud 2025.1.3

## [0.4.1] - 2026-08-25

### Changed
- Extended CORS configuration to support `10.147.20.*` and `172.16.201.*` networks for both HTTP and HTTPS

### Technical
- Java 25, Spring Boot 4.1.1, Spring Cloud 2025.1.3

## [0.4.0] - 2026-08-24

### Added
- Added new service route for 'tesoreria-aura-service' (`/api/tesoreria/aura/**`)
- Added CI/CD workflows for develop and staging environments with automated deployment

### Changed
- Renamed route ID from 'mercadopago-service' to 'tesoreria-mercadopago-service' for consistency

### Technical
- Java 25, Spring Boot 4.1.1, Spring Cloud 2025.1.3

## [0.3.0] - 2026-06-15

### Added
- Added new service routes for 'tesoreria-guarani-service' (`/api/tesoreria/guarani/**`) and 'tesoreria-umhub-service' (`/api/tesoreria/umhub/**`)
- Extended CORS configuration to support `192.168.1.*` network

### Changed
- Updated Spring Boot version to 4.1.0 (from 4.0.7)
- Updated Spring Cloud version to 2025.1.3 (from 2025.1.1)
- Updated architecture and deployment diagrams with new services

### Technical
- Java 25, Spring Boot 4.1.1, Spring Cloud 2025.1.3

## [0.2.0] - 2026-05-07

### Added
- Added CORS configuration for local development and internal networks (CorsConfig.java)
- Added new service route for 'haberes-etec-service' (`/api/haberes/etec/**`)

### Changed
- Updated Spring Boot version to 4.0.6 (from 4.0.5)
- Updated architecture and deployment diagrams to reflect current state (removed Config-Server, updated service list)

### Technical
- Java 25, Spring Cloud 2025.1.0

## [0.1.2] - 2026-04-04

### Changed
- Updated Spring Boot version to 4.0.5 (from 4.0.2)
- Updated GitHub Actions to latest versions (checkout@v6, setup-java@v5, cache@v5, deploy-pages@v5, docker actions@v4-v7)
- Updated Maven workflow Dockerfile configuration

### Technical
- Migrated from Eureka to Consul for service discovery (from previous release)
- Updated Java version to 25

## [0.1.1] - 2026-02-03

### Changed
- Updated Java version to 25 (from 24)
- Updated Spring Boot version to 4.0.2 (from 3.5.8)
- Updated Spring Cloud version to 2025.1.0 (from 2025.0.0)
- Enhanced CI/CD workflow with JDK 25 support
- Updated Dockerfile to use Eclipse Temurin 25 JRE

## [0.1.0] - 2025-07-20

### Added
- Added new service route for 'haberes-novedades-proxy'
- Added SonarCloud integration for code quality analysis
- Added comprehensive documentation with Mermaid diagrams
- Added multi-stage Docker build for optimized images

### Changed
- Updated Spring Boot version to 3.5.3
- Enhanced CI/CD workflow with improved GitHub Actions
- Improved Docker security with non-root user and minimal image
- Updated documentation generation process

### Security
- Implemented security best practices in Docker container
- Added container vulnerability scanning in CI/CD

## [0.0.1-SNAPSHOT] - 2025-07-19

### Added
- Configuración inicial del proyecto Spring Cloud Gateway
- Integración con Eureka Client para service discovery
- Implementación de Caffeine Cache
- Sistema de documentación automática con GitHub Pages y Wiki
- Configuración de CI/CD con GitHub Actions
- Soporte para Docker y Docker Compose
- Actuator endpoints para monitoreo
- Enrutamiento a múltiples servicios (haberes, tesoreria, mercadopago, afipws, chequera)
- Scripts de generación automática de documentación

### Changed
- Migración a Java 24
- Actualización a Spring Boot 3.5.0
- Actualización a Spring Cloud 2025.0.0
- Actualización de dependencias y configuración
- Mejoras en el pipeline de CI/CD
- Optimización del Dockerfile

### Removed
- Config Server (migración a Eureka)
- Dependencias obsoletas

### Technical
- Configuración de logging mejorada
- Actualización de versiones de Spring Boot y Spring Cloud
- Mejoras en la configuración de Eureka
- Optimización de la configuración de caché

---

**Nota:** Este changelog se basa únicamente en el historial de git verificable. Los commits incluyen:
- Migración a Java 24 (3 semanas atrás)
- Actualizaciones de documentación y dependencias (3-4 meses atrás)
- Implementación de sistema de documentación automática (4 meses atrás)
- Upgrade a Spring Boot 3.4.2 y agregado de Caffeine cache
- Actualizaciones de versiones de Spring Boot y Spring Cloud
- Configuración de Eureka y eliminación de config server
- Implementación de facturador
- Mejoras en pipeline
- Agregado de Actuator
- Configuración de Docker 