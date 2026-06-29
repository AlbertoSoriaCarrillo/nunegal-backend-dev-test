# Prueba técnica backend: productos similares

Aplicación Java que implementa exclusivamente el contrato de productos similares de
[`backendDevTest`](https://github.com/dalogax/backendDevTest):

```text
GET /product/{productId}/similar
```

La API consulta los identificadores similares en el mock externo, recupera sus detalles y devuelve
el array completo en el mismo orden de similitud. No incluye frontend, catálogo local, carrito,
imágenes ni endpoints adicionales.

## Stack

- Java 25
- Spring Boot 3.5
- Spring WebFlux y WebClient
- Maven
- JUnit 5, Mockito, AssertJ, Reactor Test y WebTestClient

## Requisitos

- JDK 21
- Maven 3.6.3 o posterior
- Docker y Docker Compose para ejecutar la infraestructura del repositorio original

## Arrancar los mocks originales

Desde una copia del repositorio original `backendDevTest`:

```bash
docker-compose up -d simulado influxdb grafana
```

El mock de productos queda disponible por defecto en `http://localhost:3001`.

## Arrancar la aplicación

Desde este proyecto:

```bash
mvn spring-boot:run
```

La aplicación escucha por defecto en el puerto `5000`.

## Probar el endpoint

```bash
curl http://localhost:5000/product/1/similar
```

Respuesta esperada con los mocks originales:

```json
[
  {"id":"2","name":"Dress","price":19.99,"availability":true},
  {"id":"3","name":"Blazer","price":29.99,"availability":false},
  {"id":"4","name":"Boots","price":39.99,"availability":true}
]
```

## Ejecutar los tests

```bash
mvn test
```

Los tests cubren el controller, la traducción a 404, la conservación del orden aunque las respuestas
terminen desordenadas y el cliente HTTP contra un servidor mock real, incluido su timeout.

## Configuración

La configuración se encuentra en `src/main/resources/application.yml` y puede sobrescribirse mediante
variables de entorno:

| Variable | Valor por defecto | Uso |
| -- | --: | -- |
| `SERVER_PORT` | `5000` | Puerto HTTP de la aplicación |
| `PRODUCT_API_BASE_URL` | `http://localhost:3001` | URL base del mock externo |
| `PRODUCT_API_CONNECT_TIMEOUT` | `1s` | Límite para establecer la conexión |
| `PRODUCT_API_RESPONSE_TIMEOUT` | `6s` | Límite total por llamada externa |
| `SIMILAR_PRODUCTS_DETAIL_CONCURRENCY` | `8` | Máximo de detalles concurrentes por petición |

Las duraciones usan el formato de Spring (`500ms`, `2s`, etc.).

## Decisiones técnicas

### Paralelismo y orden

Los detalles se solicitan en paralelo mediante `flatMapSequential`. Así se reduce la latencia al máximo
de las llamadas individuales, en vez de su suma, pero el resultado sigue exactamente el orden recibido
desde `similarids`. El flujo es reactivo de extremo a extremo y no bloquea hilos mientras espera E/S.

### Errores y resiliencia

- Un `404` de `similarids` se traduce a `404 Not Found`, como exige el contrato.
- Si un detalle individual devuelve `404`, se cancela la agregación y se devuelve `404`. Los mocks
  originales incluyen expresamente este escenario; omitir ese producto produciría una lista incompleta.
- Un `5xx`, una respuesta inválida o un fallo de transporte del mock se traduce a `502 Bad Gateway`.
- Una conexión o respuesta que exceda el límite se traduce a `504 Gateway Timeout`.
- El timeout de respuesta por defecto es de 6 segundos: permite el mock lento de 5 segundos del
  repositorio original y evita esperar los 50 segundos del escenario extremadamente lento.
- Si `similarids` devuelve una lista vacía, la respuesta es `200 OK` con `[]`.

Las respuestas de error tienen un cuerpo JSON estable con fecha, estado, mensaje y ruta. Los errores
esperados generan logs breves; los fallos inesperados conservan su stack trace.

### Prioridades

Se ha priorizado claridad (capas pequeñas y responsabilidades explícitas), rendimiento (E/S no bloqueante
y llamadas paralelas) y resiliencia (timeouts y traducción controlada de fallos), sin añadir lógica ni
endpoints fuera del alcance de la prueba.
