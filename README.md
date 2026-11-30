# Backend TCG

API REST para el catálogo y las operaciones de una tienda de cartas TCG. Está construida con Java 21, Spring Boot, Spring MVC, Spring Data JPA y MySQL.

## Requisitos

- Java 21.
- Docker con Docker Compose para ejecutar MySQL.
- El repositorio de referencia `TCG_PROJECT_MAGIC_EVOLVED`, que contiene el `docker-compose.yml` y el SQL inicial de la base de datos.

## Iniciar la base de datos

En el repositorio de referencia, entra a `database/`, crea el archivo `.env` a partir de `.env.example` y configura las contraseñas de MySQL:

```powershell
Copy-Item .env.example .env
```

Luego inicia el contenedor:

```powershell
docker compose up -d
```

El servicio publica MySQL en `localhost:3307` y crea la base `tcg_poke_magic`. El usuario de aplicación es `tcg_app`. El SQL de `database/init/` se ejecuta al inicializar un volumen de base de datos nuevo.

> El archivo `.env` lo utiliza Docker Compose; Spring Boot no lo carga automáticamente. No guardes contraseñas reales en este README ni en archivos versionados.

## Configurar y ejecutar el backend

Desde la raíz de este proyecto, define `DB_PASSWORD` con el mismo valor que `MYSQL_PASSWORD` en el `.env` de la base de datos. La URL y el usuario ya tienen valores predeterminados para el contenedor del proyecto; puedes reemplazarlos con `DB_URL` y `DB_USERNAME` si hace falta.

En PowerShell:

```powershell
$env:DB_PASSWORD = "<valor de MYSQL_PASSWORD>"
.\mvnw.cmd spring-boot:run
```

En Linux/macOS:

```bash
export DB_PASSWORD="<valor de MYSQL_PASSWORD>"
./mvnw spring-boot:run
```

La aplicación valida las tablas existentes al iniciar (`spring.jpa.hibernate.ddl-auto=validate`); no crea ni modifica el esquema. La conexión se configura en `src/main/resources/application.properties`.

## Endpoints

La base de las rutas es `/api`. Las solicitudes y respuestas usan JSON.

### Productos

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/productos` | Lista productos activos e inactivos. |
| `GET` | `/api/productos/{id}` | Obtiene un producto. |
| `POST` | `/api/productos` | Crea un producto. |
| `PUT` | `/api/productos/{id}` | Reemplaza los datos editables del producto. |
| `DELETE` | `/api/productos/{id}` | Desactiva el producto (`activo=false`); no lo elimina físicamente. |

Ejemplo para crear o actualizar:

```json
{
  "game": "Pokemon",
  "name": "Pikachu",
  "description": "Carta coleccionable",
  "price": 5000,
  "image": "/images/pikachu.webp",
  "stock": 10,
  "activo": true
}
```

`game`, `name` y `price` son obligatorios. El precio y el stock deben ser mayores o iguales a cero. Si se omite `stock` en una creación o reemplazo, se usa `0`; si se omite `activo`, se usa `true`.

### Usuarios

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/usuarios` | Lista usuarios. |
| `GET` | `/api/usuarios/{id}` | Obtiene un usuario. |
| `POST` | `/api/usuarios` | Crea un usuario. |
| `PUT` | `/api/usuarios/{id}` | Actualiza nombre, email y rol; permite cambiar la contraseña. |
| `DELETE` | `/api/usuarios/{id}` | Desactiva el usuario (`activo=false`). |

Ejemplo de creación:

```json
{
  "nombre": "Ana Pérez",
  "email": "ana@example.com",
  "password": "una-clave-segura",
  "rolId": 2,
  "activo": true
}
```

La contraseña debe tener al menos 8 caracteres y se almacena con BCrypt. Nunca se devuelve `password_hash` en las respuestas. El SQL inicial define `rolId=1` como `ADMIN` y `rolId=2` como `CLIENTE`. En la actualización, `password` es opcional: si se omite, se conserva la contraseña actual.

### Pedidos

| Método | Ruta | Acción |
|---|---|---|
| `GET` | `/api/pedidos` | Lista pedidos con sus detalles. |
| `GET` | `/api/pedidos/{id}` | Obtiene un pedido con sus detalles. |
| `POST` | `/api/pedidos` | Crea un pedido y sus líneas en una transacción. |
| `PUT` | `/api/pedidos/{id}` | Cambia el estado del pedido. |
| `DELETE` | `/api/pedidos/{id}` | Cancela un pedido pendiente y devuelve el stock. |

Ejemplo de creación:

```json
{
  "usuarioId": 1,
  "detalles": [
    { "productoId": 1, "cantidad": 2 },
    { "productoId": 3, "cantidad": 1 }
  ]
}
```

El servidor valida que el usuario esté activo, comprueba el stock y que los productos estén activos, toma el precio actual de cada producto, calcula el total y descuenta el inventario. No se aceptan productos repetidos en las líneas del mismo pedido. Cada pedido admite hasta 100 líneas.

`PUT /api/pedidos/{id}` recibe únicamente el estado, por ejemplo:

```json
{ "estado": "PAGADO" }
```

Las transiciones permitidas son `PENDIENTE` → `PAGADO` → `ENVIADO` → `COMPLETADO`; un pedido `PENDIENTE` también puede pasar a `CANCELADO`. Las líneas y sus precios quedan como registro de la compra original.

### Roles y detalles de pedido

`Rol` tiene entidad y repositorio, pero no CRUD público: los roles iniciales se cargan desde el SQL. `DetallePedido` se administra a través de su pedido; no tiene CRUD independiente para evitar cambios que dejen desactualizados el total o el stock.

## Respuestas de error

Los errores de la API usan un objeto JSON con fecha, código HTTP, mensaje, ruta y, cuando corresponde, detalles de validación. Los casos manejados incluyen datos inválidos (`400`), recurso inexistente (`404`) y conflictos de integridad o estado (`409`).

## Documentación y pruebas

La dependencia de Springdoc está incluida. Con la aplicación iniciada, la interfaz Swagger está en:

```text
http://localhost:8080/swagger-ui/index.html
```

Ejecuta las pruebas con:

```powershell
.\mvnw.cmd test
```

Por ahora la prueba existente solo verifica la carga del contexto y requiere que la conexión a MySQL esté disponible, porque Hibernate valida el esquema al iniciar.

## Estado y pendientes conocidos

- Spring Security está incluido, pero todavía no hay login/JWT ni autorización propia por rol. La seguridad predeterminada de Spring Boot puede exigir autenticación; todavía no hay reglas que limiten las rutas a `ADMIN` o al dueño del pedido.
- `GET /api/pedidos` devuelve la lista completa y las rutas de usuarios no están filtradas por el usuario autenticado. No se deben exponer a usuarios finales hasta implementar autorización y aislamiento por propietario.
- No hay configuración CORS específica para el frontend ni paginación/filtros de listados.
- El esquema inicial se mantiene en el proyecto de referencia; todavía no hay migraciones versionadas propias del backend.
