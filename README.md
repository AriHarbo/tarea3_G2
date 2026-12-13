# ASC WEB - Tarea 3 (Grupo 2)

Proyecto base en Java 25 y Spring Boot 4.1.2 para los maestros de configuración y contabilidad.
Backend en `backend/`, frontend independiente en `frontend/` (React 18 + Vite 6 + TypeScript).

## Alcance

Seis tablas CRUD del esquema del tenant (`tenant_risoflin`):

- `establishments` - Establecimientos
- `emission_points` - Puntos de emisión
- `sri_document_sequences` - Secuencias SRI
- `document_sequences` - Secuencias de documentos
- `warehouses` - Almacenes
- `pos_terminals` - Puntos de venta

Cada pantalla incluye listado con paginación, búsqueda y ordenamiento del lado del servidor,
crear, editar, ver detalle, eliminación lógica, activar/inactivar, validaciones, permisos y auditoría.
No hay login ni selección de empresa: la empresa, el usuario y los permisos se leen del token firmado.

## Arranque

### Backend

1. Copiar `.env.example` como `.env` (en la raíz del proyecto) y completar los valores.
   La base de Tarea 3 es `asc_dev_2`.
2. Se requiere JDK 25 o superior.
3. Ejecutar desde la raíz:

```
./mvnw -pl backend spring-boot:run
```

Para Swagger, agregar el perfil `dev`:

```
./mvnw -pl backend spring-boot:run -Dspring-boot.run.profiles=dev
```

Si Maven falla con `release version 25 not supported`, la terminal está usando un JDK menor.
Verificar con `./mvnw -version` y apuntar `JAVA_HOME` a un JDK 25+.

### Frontend

```
cd frontend
npm ci
npm run dev
```

El proxy de Vite envía `/api` a `http://localhost:8080`.

## Tokens de prueba

Los tokens de prueba se guardan en `.env.tokens` (no se versiona). El token activo se copia
a `.env` en la variable `TEST_TOKEN` y el backend lo valida y descifra en un filtro.
Los permisos se verifican siempre contra la base de datos, nunca solo contra el token.

## Reglas técnicas

- No se permite Flyway, Liquibase ni otra herramienta de migración: no se crean ni se migran tablas.
  `ddl-auto` está en `none`.
- Tarea 3 exige contenedores separados para backend y frontend, más `docker-compose.yml`.
- Swagger solo en el perfil `dev`.
- Los módulos siguen la estructura `api / domain / application / infrastructure`:
  `domain` y `application` no usan Spring.
- Comentarios en inglés; textos de interfaz en español.
- `shared/NotationExample.java` es la guía de estilo: léela antes de escribir código y bórrala al terminar.

## Esquema

Base `asc_dev_2`:

- Esquema `public`: catálogos compartidos (tipos de documento SRI, centros de costo, etc.).
- Esquema `tenant_risoflin`: tablas de la empresa, incluidas las seis de esta tarea.

Todas las tablas de negocio comparten columnas de auditoría:
`created_at`, `created_by`, `updated_at`, `updated_by`, `deleted_at`, `deleted_by`.
Las reglas de unicidad son índices parciales `WHERE deleted_at IS NULL`.
