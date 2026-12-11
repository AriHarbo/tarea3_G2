# Menú (plantilla)

Proyecto base en Java 25 y Spring Boot 4.1.2 para construir el menú de la aplicación. Backend en `backend/`, frontend en `frontend/` (vacío por ahora).

## Arranque

1. Copiar `.env.example` como `.env` (en la raíz del proyecto) y completar los valores.
2. Se requiere JDK 25. 
3. Ejecutar desde la raíz:

```
./mvnw -pl backend spring-boot:run
```

Para tener Swagger, agregar el perfil `dev`:

```
./mvnw -pl backend spring-boot:run -Dspring-boot.run.profiles=dev
```


## Reglas técnicas

- No se permite Flyway, Liquibase ni ninguna otra herramienta de migración de base de datos: no se crean ni se migran tablas. `ddl-auto` está en `none`.
- No se permite Docker.
- Swagger solo en el perfil `dev`.
- Los módulos siguen la estructura `api / domain / application / infrastructure`: `domain` y `application` no usan Spring.
- `shared/NotationExample.java` es la guía de estilo; léela antes de escribir código y bórrala al terminar.

## Datos

Son 13 tablas en dos grupos.

**Esquema `platform`**

- `tenants`
- `modules`
- `plans`
- `plan_modules`
- `tenant_subscriptions`

**Esquema del tenant** (el nombre se obtiene de `platform.tenants.schema_name`)

- `companies`
- `company_settings`
- `parties`
- `persons`
- `organizations`
- `party_identifications`
- `user_accounts`
- `user_security_roles`


## Entrega

Un archivo `.zip` del proyecto, sin `target/` y sin `.env`, construido con Maven.
