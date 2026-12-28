# Kata 7 — Integración y entrega continua con GitHub Actions

Este repositorio automatiza el ciclo de compilación, pruebas unitarias, empaquetado y publicación de artefactos para un microservicio HTTP de catálogo de libros desarrollado en Java 17 con Javalin 6.4.0 y Maven (reutilizando la base de la Kata 5).

## Requisitos previos

* **Java 17** o superior (Temurin recomendado).
* **Maven 3.x** (instalado en el sistema o el integrado en IntelliJ IDEA).
* **Git** para el control de versiones y creación de etiquetas (`tags`).

## Arquitectura y estructura del proyecto

* **`src/main/java/software/ulpgc/katas/Main.java`**: Servicio HTTP que expone los endpoints del catálogo y gestiona el registro y la baja en Consul. Se refactorizó extrayendo los métodos `createApp`, `registerInConsul` y `deregisterFromConsul` para permitir pruebas unitarias aisladas sin depender de servicios externos ni puertos fijos.
* **`src/test/java/software/ulpgc/katas/MainTest.java`**: Suite de pruebas con JUnit 5 que levanta la aplicación en un puerto libre aleatorio (`0`) y simula un servidor Consul local para validar respuestas, cabeceras y tolerancia a fallos.
* **`.github/workflows/tests-and-release.yaml`**: Pipeline de GitHub Actions que ejecuta las pruebas, genera el `.jar` y publica las GitHub Releases automáticamente.
* **`pom.xml`**: Gestión de dependencias (Javalin y JUnit 5), versión del proyecto y configuración de compilación con Maven.

## Endpoints y configuración

El servicio expone las siguientes rutas HTTP:

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/health` | Comprobación de estado (`200 OK`). |
| `GET` | `/api/v1/books` | Devuelve el listado de libros en formato v1 (array de títulos) y la cabecera `X-Catalog-Node`. |
| `GET` | `/api/v2/books` | Devuelve el listado de libros en formato v2 (array de objetos) y la cabecera `X-Catalog-Node`. |

Variables de entorno admitidas (con sus valores por defecto):

| Variable | Valor por defecto | Uso |
| :--- | :--- | :--- |
| `SERVICE_NAME` | `catalog-v1` | Nombre del servicio registrado en Consul. |
| `NODE_ID` | `node-1` | Identificador del nodo devuelto en `X-Catalog-Node` y en el JSON. |
| `SERVICE_HOST` | `localhost` | Dirección host anunciada al registro de servicios. |
| `PORT` | `8080` | Puerto de escucha del servidor HTTP. |
| `CONSUL_URL` | `http://consul:8500` | URL base del agente Consul. |

## Pruebas unitarias

Las pruebas cubren el comportamiento principal sin necesidad de levantar Docker ni Consul:

* Verificación del endpoint `/health` (`200 OK` y cuerpo `OK`).
* Verificación de `/api/v1/books` y `/api/v2/books` (código `200`, `Content-Type: application/json`, cabecera `X-Catalog-Node` y estructura exacta del JSON).
* Envío correcto de la petición `PUT` al endpoint de registro de un Consul simulado.
* Manejo de errores cuando Consul no está disponible (`registerInConsul` devuelve `false`).
* *(Opcional, según tus commits)* Validación de `deregisterFromConsul` ante fallo de conexión y respuesta `404` en rutas inexistentes.

Para ejecutarlas en local con Maven:

```bash
mvn test
