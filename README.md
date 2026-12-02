# Backend TCG

API REST para el catálogo y las operaciones de una tienda de cartas TCG. Está construida con Java 21, Spring Boot, Spring MVC, Spring Data JPA y PostgreSQL. La base de datos de producción está alojada en Neon.

## Requisitos

- Java 21.
- Maven Wrapper incluido en el repositorio.
- Una base PostgreSQL con el esquema del proyecto. Para producción se usa Neon.
- Docker para construir y ejecutar el backend en Render con el `Dockerfile` incluido.

## Configurar Neon y ejecutar localmente

La aplicación lee la conexión desde variables de entorno. La URL JDBC y el usuario tienen valores predeterminados para la base Neon configurada en `application.properties`; define la contraseña localmente y no la guardes en el repositorio.

```powershell
$env:DB_PASSWORD = "<contraseña actual de Neon>"
$env:JWT_SECRET = "<secreto largo y aleatorio>"
.\mvnw.cmd spring-boot:run
```

Para conectarte a otra base, también puedes definir `DB_URL` y `DB_USERNAME`. `DB_URL` debe tener formato JDBC de PostgreSQL, por ejemplo `jdbc:postgresql://<host>:5432/<base>?sslmode=require`.

En Linux/macOS:

```bash
export DB_PASSWORD="<contraseña actual de Neon>"
export JWT_SECRET="<secreto largo y aleatorio>"
./mvnw spring-boot:run
```

La aplicación valida las tablas existentes al iniciar (`spring.jpa.hibernate.ddl-auto=validate`); no crea ni modifica el esquema. El esquema PostgreSQL debe estar desplegado previamente en Neon. La conexión y el puerto se configuran en `src/main/resources/application.properties`.

## Desplegar en Render

El `Dockerfile` compila el proyecto con Java 21 y ejecuta el JAR como servicio web. Para desplegarlo:

1. Sube este repositorio a GitHub junto con `Dockerfile` y los cambios de configuración.
2. En Render, selecciona **New → Web Service** y conecta el repositorio y la rama del backend.
3. Selecciona **Docker** como runtime. Deja el directorio raíz vacío si `pom.xml` y `Dockerfile` están en la raíz del repositorio.
4. En **Environment**, configura:

   | Variable | Valor |
   |---|---|
   | `DB_URL` | URL JDBC de Neon con `sslmode=require` y `channelBinding=require` |
   | `DB_USERNAME` | Usuario de la base Neon |
   | `DB_PASSWORD` | Contraseña vigente de Neon, guardada como secreto |
   | `JWT_SECRET` | Secreto largo y aleatorio para firmar los tokens |
   | `CORS_ALLOWED_ORIGINS` | URL del frontend, por ejemplo `https://tu-frontend.vercel.app` |

5. Opcionalmente, define `/api/productos` como ruta de health check; es un endpoint GET público.
6. Crea el servicio y revisa los logs del primer despliegue. Render entregará una URL como `https://<servicio>.onrender.com`.

El servicio escucha en la variable `PORT` que Render proporciona (el valor local predeterminado es `10000`). Cuando termine el despliegue, comprueba la API en `https://<servicio>.onrender.com/api/productos` y configura el frontend para llamar a esa URL.

> En el plan gratuito, Render suspende el servicio tras 15 minutos sin tráfico; la siguiente solicitud puede tardar cerca de un minuto mientras vuelve a iniciar. Ese plan sirve para pruebas y demostraciones, pero no mantiene el backend activo continuamente.

No incluyas contraseñas, `JWT_SECRET` ni otros secretos en el README, el `Dockerfile` o archivos versionados. Configúralos como variables secretas en Render.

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
http://localhost:10000/swagger-ui/index.html
```

Ejecuta las pruebas con:

```powershell
.\mvnw.cmd test
```

Por ahora la prueba existente solo verifica la carga del contexto y requiere que PostgreSQL esté disponible y contenga el esquema que Hibernate valida al iniciar.

## Estado y pendientes conocidos

- El backend incluye login y JWT. Los productos GET son públicos; las operaciones administrativas y de pedidos están protegidas según las reglas de `SecurityConfig`.
- `GET /api/pedidos` está restringido a `ADMIN`; no hay una ruta para que un cliente consulte únicamente sus propios pedidos.
- CORS se configura con `CORS_ALLOWED_ORIGINS`; actualiza ese valor al dominio desplegado del frontend.
- El esquema inicial se mantiene en el proyecto frontend/referencia; el backend valida el esquema, pero todavía no gestiona migraciones versionadas.
