<div align="center">
  <h1>Gluten Free Map</h1>
  <p><strong>Plataforma de microservicios para el descubrimiento de restaurantes aptos para celíacos con workflow de revisión basado en eventos</strong></p>

  <!-- Badges -->
  <p>
    <img src="https://img.shields.io/badge/Java-21-%23ED8B00?logo=openjdk" alt="Java 21">
    <img src="https://img.shields.io/badge/Spring_Boot-3.4.4-%236DB33F?logo=springboot" alt="Spring Boot 3.4.4">
    <img src="https://img.shields.io/badge/Spring_Cloud-2024.0.1-%236DB33F?logo=spring" alt="Spring Cloud 2024.0.1">
    <img src="https://img.shields.io/badge/Apache_Kafka-3.9-%23231F20?logo=apachekafka" alt="Kafka 3.9">
    <img src="https://img.shields.io/badge/PostgreSQL-16-%234169E1?logo=postgresql" alt="PostgreSQL 16">
    <img src="https://img.shields.io/badge/Keycloak-26.1-%23E9622E?logo=keycloak" alt="Keycloak 26.1">
    <img src="https://img.shields.io/badge/MinIO-2025-%23CD5C5C?logo=minio" alt="MinIO">
    <img src="https://img.shields.io/badge/Docker_Compose-✓-%232496ED?logo=docker" alt="Docker Compose">
    <img src="https://img.shields.io/badge/License-MIT-yellow.svg" alt="License MIT">
  </p>
</div>

---

## 📋 Tabla de contenidos

- [Descripción general](#-descripción-general)
- [Arquitectura](#-arquitectura)
- [Tech Stack](#-tech-stack)
- [Estructura del proyecto](#-estructura-del-proyecto)
- [Ciclo de vida de una propuesta](#-ciclo-de-vida-de-una-propuesta)
- [Quick Start](#-quick-start)
- [API Reference](#-api-reference)
- [Estado del proyecto](#-estado-del-proyecto)
- [Autor](#-autor)

---

## 🧩 Descripción general

**Gluten Free Map** es una plataforma backend construida con una arquitectura de microservicios que permite:

1. **A los usuarios** — proponer restaurantes como aptos para celíacos adjuntando un documento Word con el menú libre de gluten.
2. **A los revisores** — validar, aprobar o rechazar dichas propuestas mediante un panel con control de acceso por roles (`ADMIN`, `REVIEWER`).
3. **Al público** — consultar únicamente los restaurantes que han superado el proceso de revisión.

El sistema sigue un modelo **event-driven**: las propuestas se procesan de forma asíncrona a través de Apache Kafka, lo que desacopla la recepción de solicitudes de su validación y persistencia.

---

## 🏗️ Arquitectura

```mermaid
graph TD
    Client["Frontend Astro :4321"] -->|HTTP :8080| Gateway["sg-api-gateway"]
    Gateway -->|LB| Restaurant["sg-restaurant :8081"]
    Gateway -->|Registro| Eureka["sg-eureka-server :8761"]
    Gateway -->|Validación JWT| Keycloak["Keycloak :8180"]

    Restaurant -->|Persistencia| PostgreSQL[("PostgreSQL 16")]
    Restaurant -->|Produce| KafkaK{"Kafka 3.9"}

    Processor["sg-submission-processor :8082"] -->|Consume| KafkaK
    Processor -->|Almacena/Descarga| MinIO[("MinIO :9000")]
    Processor -->|Produce| KafkaK

    KafkaK -->|Consume| Restaurant

    Reviewer["Revisor ADMIN/REVIEWER"] -->|HTTP| Gateway
    User["Usuario público"] -->|HTTP| Gateway

    style Client fill:#3b82f6,color:#fff
    style User fill:#3b82f6,color:#fff
    style Reviewer fill:#f59e0b,color:#fff
    style Gateway fill:#8b5cf6,color:#fff
    style Eureka fill:#6b7280,color:#fff
    style Keycloak fill:#e9622e,color:#fff
    style Restaurant fill:#10b981,color:#fff
    style Processor fill:#f59e0b,color:#fff
    style PostgreSQL fill:#4169e1,color:#fff
    style KafkaK fill:#231f20,color:#fff
    style MinIO fill:#cd5c5c,color:#fff
```

### Componentes

| Servicio | Puerto | Responsabilidad |
|----------|--------|----------------|
| **sg-api-gateway** | `:8080` | Puerta de entrada única. Enruta peticiones, valida JWTs con Keycloak y aplica control de roles. |
| **sg-eureka-server** | `:8761` | Registro y descubrimiento de servicios (Netflix Eureka). |
| **sg-restaurant** | `:8081` | Lógica de negocio principal: CRUD de propuestas, base de datos PostgreSQL y comunicación Kafka. |
| **sg-submission-processor** | `:8082` | Procesador asíncrono: consume eventos, valida documentos Word contra MinIO y publica resultados. |
| **frontend** | `:4321` | Interfaz Astro: mapa, filtros y formulario comunitario para aportar restaurantes. |
| **Keycloak** | `:8180` | Proveedor OAuth2/OIDC para autenticación y autorización con roles. |
| **MinIO** | `:9001` | Almacenamiento S3-compatible para los documentos Word adjuntos. |

---

## 🛠️ Tech Stack

| Capa | Tecnología |
|------|-----------|
| **Lenguaje** | Java 21 |
| **Framework** | Spring Boot 3.4.4, Spring Cloud 2024.0.1 |
| **Service Discovery** | Netflix Eureka |
| **API Gateway** | Spring Cloud Gateway (WebFlux reactivo) |
| **Base de datos** | PostgreSQL 16 + Flyway (migraciones) |
| **Mensajería** | Apache Kafka 3.9 (tópicos: `restaurant-submission-created`, `restaurant-submission-processed`) |
| **Almacenamiento objetos** | MinIO (API S3) |
| **Autenticación** | Keycloak 26.1 (OAuth2, JWT, RBAC) |
| **Procesamiento documentos** | Apache POI 5.3.0 (`.docx`) |
| **Geocodificación** | Nominatim (OpenStreetMap) vía RestClient |
| **Frontend** | Astro 5 + React 19 + Leaflet 1.9 |
| **Autocompletado direcciones** | Photon (Komoot) |
| **Contenedores** | Docker + Docker Compose |
| **Build** | Maven (multi-módulo) |

---

## 📁 Estructura del proyecto

```
gluten-free-map/
│
├── sg-api-gateway/                   # Spring Cloud Gateway
│   └── src/main/java/.../
│       ├── GatewayApplication.java
│       └── SecurityConfig.java       # Rutas públicas vs protegidas por rol
│
├── sg-eureka-server/                 # Netflix Eureka Server
│   └── src/main/java/.../
│       └── EurekaServerApplication.java
│
├── sg-restaurant/                    # Core de negocio
│   └── src/main/
│       ├── java/.../
│       │   ├── RestaurantApplication.java
│       │   ├── GeocodingService.java      # Cliente Nominatim (lat/lng + bbox)
│       │   ├── GlobalExceptionHandler.java
│       │   ├── controller/
│       │   │   └── SubmissionController.java   # Endpoints públicos, revisión e internos
│       │   ├── model/
│       │   │   ├── RestaurantSubmission.java   # Entidad JPA principal
│       │   │   ├── MenuDish.java              # Entidad JPA de platos
│       │   │   ├── SubmissionStatus.java       # Enum: PENDING → ... → APPROVED
│       │   │   └── Requests.java              # DTOs y eventos
│       │   ├── repository/
│       │   │   ├── SubmissionRepository.java
│       │   │   └── MenuDishRepository.java
│       │   ├── service/                        # (business logic)
│       │   └── security/
│       │       └── SecurityConfig.java
│       └── resources/
│           └── db/migration/
│               ├── V1__create_submissions.sql
│               ├── V2__create_menu_dishes.sql
│               ├── V3__add_coordinates_to_submissions.sql
│               └── V4__add_bbox_to_submissions.sql
│
├── sg-submission-processor/          # Procesador asíncrono
│   └── src/main/java/.../
│       ├── ProcessorApplication.java
│       ├── SubmissionProcessor.java       # @KafkaListener + validación Word
│       └── TemplateGenerator.java         # Genera plantilla .docx de referencia
│
├── frontend/                         # Astro + React + Leaflet
│   └── src/
│       ├── pages/index.astro         # Mapa y filtros públicos
│       ├── pages/colabora.astro      # Formulario de aportación
│       ├── components/
│       │   ├── MapExplorer.jsx       # Mapa Leaflet + popup de restaurantes
│       │   └── CollaborateForm.jsx   # Formulario con autocompletado Photon
│       ├── layouts/BaseLayout.astro
│       └── styles/global.css
│
├── keycloak/
│   └── gluten-free-map-realm.json    # Realm export con roles y clientes
│
├── docs/
│   └── plantilla-menu-sin-gluten.docx  # Plantilla Word de referencia
│
├── docker-compose.yml                # Orquestación PostgreSQL, Kafka, Keycloak, MinIO
├── pom.xml                           # POM padre multi-módulo
├── start-all.bat                     # Script de arranque
└── stop-all.bat                      # Script de parada
```

---

## 🔄 Ciclo de vida de una propuesta

```mermaid
sequenceDiagram
    actor U as Usuario
    actor R as Revisor (ADMIN/REVIEWER)
    participant G as API Gateway :8080
    participant S as sg-restaurant :8081
    participant K as Kafka
    participant P as sg-submission-processor :8082
    participant M as MinIO

    U->>G: POST /api/public/submissions
    G->>S: Reenvía
    S->>S: Guarda PENDING en DB
    S->>K: Publica restaurant-submission-created

    K->>P: Consume evento

    alt Sin documento adjunto
        P->>K: Publica success → NEEDS_REVIEW
    else Con documento adjunto
        P->>M: Descarga .docx
        P->>P: Valida plantilla Word
        alt Válida
            P->>S: POST /api/internal/submissions/{id}/dishes (importa platos)
            P->>K: Publica success → NEEDS_REVIEW
        else Inválida
            P->>K: Publica failure → FAILED
        end
    end

    K->>S: Consume restaurant-submission-processed
    S->>S: Actualiza estado en DB

    R->>G: GET /api/review/submissions (Bearer JWT)
    G->>S: Reenvía (requiere rol ADMIN o REVIEWER)
    S-->>R: Propuestas en NEEDS_REVIEW

    R->>G: POST /api/review/submissions/{id}
    G->>S: Reenvía
    S->>S: Aprueba o rechaza

    U->>G: GET /api/public/restaurants
    G->>S: Reenvía
    S-->>U: Solo propuestas APPROVED
```

### Diagrama de estados

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING: Creación
    PENDING --> PROCESSING: Kafka consumer
    PROCESSING --> NEEDS_REVIEW: Documento válido o sin documento
    PROCESSING --> FAILED: Documento inválido
    NEEDS_REVIEW --> APPROVED: Revisor aprueba
    NEEDS_REVIEW --> REJECTED: Revisor rechaza
    APPROVED --> [*]
    REJECTED --> [*]
    FAILED --> [*]
```

---

## 🚀 Quick Start

### Requisitos

- [Docker Desktop](https://www.docker.com/products/docker-desktop/)
- JDK 21+
- Apache Maven 3.9+

### Pasos

```bash
# 1. Clonar el repositorio
git clone https://github.com/tu-usuario/gluten-free-map.git
cd gluten-free-map

# 2. Compilar todos los módulos
mvn clean package -DskipTests

# 3. Iniciar infraestructura y servicios
docker compose up -d

# 4. Verificar que todos los servicios están operativos
#   - Frontend:    http://localhost:4321
#   - Gateway:     http://localhost:8080/actuator/health
#   - Eureka:      http://localhost:8761
#   - Keycloak:    http://localhost:8180 (admin / admin)
#   - MinIO:       http://localhost:9001 (minioadmin / minioadmin)
```

> **Alternativa:** En Windows puedes ejecutar `start-all.bat` para arrancar todo automáticamente.

> **Configurar el backend del frontend:** por defecto el frontend apunta a `http://localhost:8080`. Para usar otra URL, define la variable de build `PUBLIC_API_URL` (en Docker se pasa como `args` al servicio `frontend`; en local como `PUBLIC_API_URL=https://api.example.com npm run build`).

Al abrir `http://localhost:4321` encontrarás el mapa público. La sección `http://localhost:4321/colabora` permite enviar la información de un restaurante y, opcionalmente, su menú Word para procesarlo.

```bash
# Para detener sin perder datos:
docker compose down

# Para detener y limpiar todo:
docker compose down -v
```

---

## 📡 API Reference

### Endpoints públicos

```http
POST /api/public/submissions
```
Crea una nueva propuesta de restaurante.

```json
{
  "name": "Restaurante La Esquina",
  "cuisineType": "Italiana",
  "address": "Calle Mayor 15",
  "postalCode": "28001",
  "locality": "Madrid",
  "fullyGlutenFree": false
}
```

```http
POST /api/public/submissions/{id}/menu
Content-Type: multipart/form-data
```

Adjunta la plantilla Word `.docx` a una propuesta en estado `PENDING`. El archivo se guarda en MinIO y Kafka activa la validación y extracción de platos. Si la cabecera de la tabla no coincide con la plantilla, la propuesta pasa a `FAILED`; si es válida, se importan los platos y pasa a `NEEDS_REVIEW`.

```http
GET /api/public/restaurants
```
Devuelve todos los restaurantes aprobados.

```http
GET /api/public/restaurants/{id}/dishes
```
Devuelve la lista de platos (`DishView`) asociados a un restaurante aprobado. Cada plato incluye nombre, descripción, ingredientes, alérgenos, si contiene gluten, riesgo de contaminación cruzada y observaciones.

---

### Endpoints de revisión (requieren rol `ADMIN` o `REVIEWER`)

```http
GET /api/review/submissions?status=NEEDS_REVIEW
```
Lista propuestas pendientes de revisión. Se puede filtrar por cualquier `SubmissionStatus` (`PENDING`, `PROCESSING`, `NEEDS_REVIEW`, `APPROVED`, `REJECTED`, `FAILED`).

```http
POST /api/review/submissions/{id}
```
Aprueba o rechaza una propuesta.

```json
{
  "approved": true,
  "comment": "Menú verificado correctamente"
}
```

```http
DELETE /api/review/submissions/{id}
```
Elimina un restaurante **únicamente si está en estado `APPROVED`**. Borra también el documento asociado en MinIO y los platos importados.

---

### Endpoints internos (no expuestos por el gateway)

Estos endpoints están bajo `/api/internal/**` y el gateway los deniega (`denyAll`). Solo se invocan en la red interna entre microservicios.

```http
POST /api/internal/submissions/{id}/dishes
```
Consumido por `sg-submission-processor` para importar los platos extraídos del `.docx`. El cuerpo es un `ImportDishesRequest` con la lista de `DishRequest`.

---

### Ejemplos con curl

```bash
# Crear propuesta
curl -X POST http://localhost:8080/api/public/submissions \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Restaurante La Esquina",
    "cuisineType": "Italiana",
    "address": "Calle Mayor 15",
    "postalCode": "28001",
    "locality": "Madrid",
    "fullyGlutenFree": false
  }'

# Adjuntar el menu Word a una propuesta creada
curl -X POST http://localhost:8080/api/public/submissions/<ID>/menu \
  -F "file=@docs/plantilla-menu-sin-gluten.docx"

# Obtener restaurantes aprobados
curl http://localhost:8080/api/public/restaurants

# Obtener los platos de un restaurante aprobado
curl http://localhost:8080/api/public/restaurants/<ID>/dishes

# Obtener token (Keycloak)
curl -X POST http://localhost:8180/realms/gluten-free-map/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=gluten-free-map-client" \
  -d "username=admin" \
  -d "password=admin" \
  -d "grant_type=password"

# Revisar propuestas (con token)
curl http://localhost:8080/api/review/submissions \
  -H "Authorization: Bearer <TOKEN>"

# Aprobar/rechazar
curl -X POST http://localhost:8080/api/review/submissions/<ID> \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"approved": true, "comment": "Verificado"}'
```

---

## 📌 Estado del proyecto

| Funcionalidad | Estado |
|---------------|--------|
| Arquitectura de microservicios con Eureka | ✅ Completado |
| API Gateway con enrutamiento y seguridad OAuth2 | ✅ Completado |
| CRUD de propuestas con estados | ✅ Completado |
| Workflow de revisión (aprobar/rechazar) | ✅ Completado |
| Roles `ADMIN` y `REVIEWER` en Keycloak | ✅ Completado |
| Procesamiento asíncrono con Kafka | ✅ Completado |
| Validación de plantilla Word (`.docx`) | ✅ Completado |
| Integración con MinIO para carga de documentos | ✅ Completado |
| Extracción de datos de platos desde Word | ✅ Completado |
| Frontend web: mapa, filtros y formulario de colaboración | ✅ Primera versión completada |
| Geocodificación automática con Nominatim (lat/lng + bbox) | ✅ Completado |
| Filtros en el mapa (100% sin gluten, búsqueda por texto) | ✅ Completado |
| Popup de restaurante con detalle de platos y enlace a Google Maps | ✅ Completado |

---

## 👤 Autor

**Juan Manuel** — [GitHub](https://github.com/tu-usuario) · [LinkedIn](https://linkedin.com/in/tu-usuario)

---

<div align="center">
  <sub>Construido con ☕, 🐳 y ❤️ para la comunidad celíaca</sub>
  <br>
  <sub>© 2025 — MIT License</sub>
</div>
