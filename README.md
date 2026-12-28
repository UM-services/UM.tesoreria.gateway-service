# UM.tesoreria.gateway-service

![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-brightgreen)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2026.0.0-brightgreen)
![Spring Cloud Gateway](https://img.shields.io/badge/Spring%20Cloud%20Gateway-WebFlux-brightgreen)
![Spring Security](https://img.shields.io/badge/Spring%20Security-JWT-green)
![Consul](https://img.shields.io/badge/Consul-Service%20Discovery-orange)
![Caffeine](https://img.shields.io/badge/Caffeine-Cache-yellow)
![Maven](https://img.shields.io/badge/Maven-3.9.x-red)
![Docker](https://img.shields.io/badge/Docker-Container-blue)
![GitHub Actions](https://img.shields.io/badge/GitHub%20Actions-CI%2FCD-blue)
![JUnit](https://img.shields.io/badge/JUnit-Tests-red)
![License](https://img.shields.io/badge/License-MIT-blue)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=UM-services_UM.tesoreria.gateway-service&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=UM-services_UM.tesoreria.gateway-service)

✒️ Autor: Daniel Quinteros

## Estado del CI/CD

[![UM.tesoreria.gateway-service CI](https://github.com/UM-services/UM.tesoreria.gateway-service/actions/workflows/maven.yml/badge.svg?branch=main)](https://github.com/UM-services/UM.tesoreria.gateway-service/actions/workflows/maven.yml)

Gateway Service para la arquitectura de microservicios de UM Tesorería. Este servicio actúa como punto de entrada único para todas las solicitudes a los microservicios, proporcionando enrutamiento dinámico, balanceo de carga y seguridad centralizada.

## Características Principales

- Enrutamiento dinámico de solicitudes a múltiples servicios
- Balanceo de carga con Consul Client
- Service discovery automático con Consul
- Control y monitoreo del tráfico
- Caché optimizado con Caffeine
- Autenticación JWT (Resource Server) para las rutas del módulo Guaraní
- Configuración CORS para desarrollo local y redes internas
- Documentación automática con GitHub Pages y Wiki
- CI/CD con GitHub Actions

## Servicios Enrutados

El gateway enruta las siguientes rutas a sus respectivos servicios:

- `/api/haberes/core/**` → haberes-core-service
- `/api/haberes/etec/**` → haberes-etec-service
- `/api/haberes/report/ui/**` → haberes-report-service (el gateway inyecta `X-API-Key`)
- `/api/haberes/report/**` → haberes-report-service
- `/api/haberes/auditoria/**` → haberes-auditoria-service
- `/api/tesoreria/core/**` → tesoreria-core-service
- `/api/tesoreria/report/**` → tesoreria-report-service
- `/api/tesoreria/facturador/**` → tesoreria-facturador-service
- `/api/tesoreria/sender/**` → tesoreria-sender-service
- `/api/tesoreria/mercadopago/**` → tesoreria-mercadopago-service
- `/api/tesoreria/aura/**` → tesoreria-aura-service
- `/api/tesoreria/guarani/**` → tesoreria-guarani-service
- `/api/tesoreria/auditoria/**` → tesoreria-auditoria-service
- `/api/tesoreria/umhub/**` → tesoreria-umhub-service
- `/api/tesoreria/compras/**` → tesoreria-compras-service
- `/api/chequera/backend/**` → tesoreria-chequera-backend
- `/api/afipws/**` → pyafipws-service

## Seguridad

El gateway valida JWT emitidos por `tesoreria-core-service` contra su JWKS
(`app.security.jwk-set-uri`, variable `APP_JWT_JWK_SET_URI`) y el issuer
`tesoreria-core`:

- `/api/tesoreria/guarani/**` requiere una identidad autenticada.
- `/api/tesoreria/core/guaraniUbicacion/**` requiere identidad; las operaciones
  distintas de `GET`/`HEAD`/`OPTIONS` exigen además el permiso
  `guarani.ubicaciones.administrar`, resuelto contra
  `/permisoEfectivo/usuario/{userId}` de `tesoreria-core-service`
  (`APP_CORE_BASE_URL`) y cacheado 2 minutos con Caffeine.
- `/actuator/health` y `/actuator/health/**` son públicos; el resto de los
  endpoints de Actuator requiere autenticación.

El resto de las rutas conserva el comportamiento anónimo previo y no pasa por
el decoder JWT: su header `Authorization` se reenvía intacto (por ejemplo, el
token HMAC propio de Haberes).

## Requisitos

- Java 25
- Maven 3.9.x o superior
- Spring Boot 4.2.0
- Spring Cloud 2026.0.0
- Docker (opcional, para contenedorización)

## Configuración

El servicio se configura a través del archivo `bootstrap.yml`. Las principales configuraciones incluyen:

- Puerto: 8080 (configurable via APP_PORT)
- Service discovery con Consul
- Rutas de servicios
- Seguridad JWT: `APP_JWT_JWK_SET_URI` (JWKS de `tesoreria-core-service`) y
  `APP_CORE_BASE_URL` (API de core para permisos efectivos)
- Configuración CORS para orígenes locales y redes internas
- Configuración de logging
- Endpoints de Actuator

## Documentación

- [Documentación Técnica](https://um-services.github.io/UM.tesoreria.gateway-service)
- [Wiki del Proyecto](https://github.com/UM-services/UM.tesoreria.gateway-service/wiki)

## Estado del Proyecto

- [Issues Activos](https://github.com/UM-services/UM.tesoreria.gateway-service/issues)
- [Milestones](https://github.com/UM-services/UM.tesoreria.gateway-service/milestones)
- [Historial de Cambios](CHANGELOG.md)

## Desarrollo

1. Clonar el repositorio:
```bash
git clone https://github.com/UM-services/UM.tesoreria.gateway-service.git
```

2. Instalar dependencias:
```bash
mvn install
```

3. Ejecutar el servicio:
```bash
mvn spring-boot:run
```

### Desarrollo con Docker

La imagen Docker es solo de runtime: requiere el JAR compilado en `target/um.tesoreria.gateway-service.jar`.

1. Compilar el JAR:
```bash
mvn -DskipTests package
```

2. Construir la imagen:
```bash
docker build -t um-tesoreria-gateway .
```

3. Ejecutar el contenedor:
```bash
docker run -p 8080:8080 um-tesoreria-gateway
```

## Contribuir

1. Fork del repositorio
2. Crear una rama para la nueva funcionalidad (`git checkout -b feature/nueva-funcionalidad`)
3. Commit de los cambios (`git commit -am 'Agrega nueva funcionalidad'`)
4. Push a la rama (`git push origin feature/nueva-funcionalidad`)
5. Crear un Pull Request

## Licencia

Este proyecto está bajo la Licencia MIT - ver el archivo [LICENSE](LICENSE) para más detalles.
