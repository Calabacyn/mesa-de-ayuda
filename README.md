# Mesa de ayuda

Sistema de tickets de soporte con **plazos de respuesta (SLA)**: cada pedido tiene un plazo de primera respuesta y otro de resolución según su prioridad, y la cola marca lo que está en riesgo o vencido antes de que sea tarde.

Proyecto de portfolio: chico a propósito, pero con las piezas de un sistema real — API por capas, seguridad con roles, reglas de negocio probadas, migraciones de base de datos, pruebas de punta a punta e integración continua.

![CI](https://github.com/Calabacyn/mesa-de-ayuda/actions/workflows/ci.yml/badge.svg)

## Demo

**[calabacyn.github.io/mesa-de-ayuda](https://calabacyn.github.io/mesa-de-ayuda/)** — se entra con un clic como usuaria o como agente, sin registrarse.

> La API corre en el plan gratuito de Render: si estuvo un rato sin uso, el primer ingreso puede tardar hasta un minuto mientras el servidor despierta. La demo usa una base en memoria que vuelve a sus datos de ejemplo en cada arranque.

| Cola de tickets (agente) |
|---|
| ![Cola de tickets con los plazos de cada pedido](docs/cola.jpg) |

| Detalle del ticket | Tablero |
|---|---|
| ![Detalle con plazos, conversación, nota interna e historial](docs/detalle.jpg) | ![Tablero con indicadores y cumplimiento de plazos](docs/tablero.jpg) |

## Qué hace

| Rol | Puede |
|---|---|
| **Usuario** | Abrir tickets, seguir sus pedidos, responder y confirmar el cierre cuando se resuelve. |
| **Agente** | Ver la cola completa con filtros, tomar y asignar tickets, responder, dejar notas internas, cambiar estado y prioridad, y ver el tablero de indicadores. |

**Plazos por prioridad**

| Prioridad | Primera respuesta | Resolución |
|---|---|---|
| Crítica | 1 h | 4 h |
| Alta | 4 h | 1 día |
| Media | 1 día | 3 días |
| Baja | 2 días | 5 días |

Cada plazo está **en plazo**, **en riesgo** (queda menos del 25 %), **vencido** o **cumplido**.

**Reglas de negocio**
- La primera respuesta pública de un agente cumple el plazo de primera respuesta; las notas internas no cuentan y el usuario no las ve.
- Los cambios de estado están validados según el rol: por ejemplo, el usuario solo puede cerrar o reabrir un ticket resuelto.
- Si el ticket espera al usuario y el usuario responde, vuelve solo a "en curso".
- Reabrir un ticket resuelto vuelve a poner en marcha el plazo de resolución.
- Cada cambio queda en el historial del ticket (quién, qué, de qué valor a cuál y cuándo).
- Un usuario que pide un ticket ajeno recibe 404, para no revelar que existe.

## Stack

- **Backend:** Java 21 · Spring Boot 4 · Spring Data JPA · Spring Security (JWT, roles) · Bean Validation · Liquibase · MySQL
- **Frontend:** React 19 · TypeScript · Vite · React Router
- **Pruebas:** JUnit 5 + MockMvc (unitarias e integración) · Playwright (punta a punta)
- **CI:** GitHub Actions

## Arquitectura del backend

API REST organizada por capas:

```
controller   → recibe el pedido HTTP y delega (sin lógica)
service      → reglas de negocio: plazos, transiciones, permisos, historial
repository   → acceso a datos con Spring Data JPA y filtros combinables (Specifications)
model        → entidades JPA y enums del dominio
dto          → objetos de entrada y salida de la API (records)
config       → seguridad, reloj inyectable, datos de demostración
exception    → errores traducidos a respuestas RFC 9457 con mensajes en español
```

El cálculo de plazos usa un `Clock` inyectado, así las pruebas fijan la hora y son deterministas.

## Endpoints

| Método | Ruta | Rol |
|---|---|---|
| POST | `/api/auth/login` | público |
| GET | `/api/users/me` | todos |
| GET | `/api/users/agents` | agente |
| GET | `/api/tickets?status=&priority=&category=&assignee=&breachedOnly=` | todos (el usuario ve solo los suyos) |
| POST | `/api/tickets` | todos |
| GET | `/api/tickets/{id}` | todos |
| PATCH | `/api/tickets/{id}` | todos (transiciones validadas por rol) |
| POST | `/api/tickets/{id}/assign` | agente |
| POST | `/api/tickets/{id}/comments` | todos (notas internas: solo agente) |
| GET | `/api/dashboard` | agente |

## Correrlo en local

Requisitos: Java 21, Node 22 y Docker.

```bash
# 1. Base de datos (MySQL en el puerto 3307)
docker compose up -d

# 2. API en http://localhost:8090
cd api
DB_PASSWORD=mesa-local JWT_SECRET=<al-menos-32-caracteres> ./mvnw spring-boot:run

# 3. Frontend en http://localhost:5290
cd web
npm install
npm run dev
```

Sin Docker, la API también arranca con una base en memoria: `./mvnw spring-boot:run -Dspring-boot.run.profiles=demo`.

Al arrancar con la base vacía se cargan 4 usuarios y 30 tickets de ejemplo, con fechas relativas al momento de arranque para que siempre haya plazos en curso, en riesgo y vencidos.

**Cuentas de prueba** (contraseña `demo1234`): `usuario@demo.com` (usuaria) y `agente@demo.com` (agente).

## Despliegue

- **Frontend:** GitHub Pages, publicado por GitHub Actions en cada cambio de `web/` (`.github/workflows/pages.yml`). La URL de la API se toma de la variable del repositorio `API_URL`.
- **API:** Render, con la imagen de `api/Dockerfile` y el blueprint `render.yaml`. Usa el perfil `demo` (base H2 en memoria) y la clave `JWT_SECRET` la genera Render: no está en el código.

## Pruebas

```bash
cd api && ./mvnw verify        # 15 pruebas JUnit: plazos y recorrido completo de la API
cd web && npm run e2e          # 8 pruebas Playwright: levanta API y frontend propios
```

## Alcance

Fuera de alcance a propósito: envío de mails, adjuntos, chat en tiempo real y varias organizaciones. Los plazos corren en horario corrido (no se pausan fuera de horario laboral ni mientras se espera al usuario).

---

Hecho por [Lara Pintos](https://graphyteo.com.ar) · [LinkedIn](https://www.linkedin.com/in/graphyteo)
