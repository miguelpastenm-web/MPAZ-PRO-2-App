# MPAZ PRO 2.0 · Backend

Backend de la app Android **MPAZ PRO 2.0**, ubicado en la carpeta `backend/` del repositorio [MPAZ-PRO-2-App](../README.md) (DSY1105, Desarrollo de Aplicaciones Móviles).

**Integrantes** · Miguel Pasten Medina y Fabián Aguilar

## Microservicios y arquitectura

Los dos módulos son aplicaciones independientes. Usan Java 17, Spring Boot 3.3.5, Spring Web para la API REST, Jakarta Bean Validation para validar los cuerpos JSON y Spring Data JPA con Hibernate para persistir en MySQL 8.4 (Docker), con H2 en archivo como perfil de respaldo. Maven compila los módulos y ejecuta las pruebas unitarias con JUnit 5 y Mockito.

Cada `controller` recibe solicitudes HTTP y valida los DTO de entrada. La capa `service` aplica las reglas de negocio y usa los `repository` de Spring Data JPA para consultar o guardar las entidades de `model`. Los manejadores de `exception` convierten los errores de validación y de negocio en respuestas HTTP.

| Microservicio | Puerto | Entidades y tablas | Base MySQL (Docker) |
|---|---:|---|---|
| `ms-resultados` | 9081 | `Resultado` → `resultados_prueba` | `resultadosdb` en `localhost:3307` |
| `ms-contenidos` | 9082 | `Objetivo` → `objetivos_aprendizaje`, `Actividad` → `actividades` | `contenidosdb` en `localhost:3308` |

Cada servicio tiene su propia base MySQL, definida en `docker-compose.yml` (contenedores `mpaz-db-resultados` y `mpaz-db-contenidos`). Los datos viven en volúmenes de Docker, se conservan entre reinicios e Hibernate actualiza el esquema al arrancar. El perfil `h2` conserva la configuración anterior (H2 en el directorio `data/` de cada módulo y consola en `/h2-console`).

Los servicios no se llaman entre sí. En resultados, `oaId` se guarda como un identificador positivo sin consultar contenidos. En contenidos, `oaId` de una actividad se comprueba contra los objetivos de su propia base.

## API REST

Los listados devuelven arreglos JSON. Para crear o actualizar un recurso envía `Content-Type: application/json` y los campos del cuerpo descritos abajo. El servidor genera el `id` al crear. Al actualizar, el `id` se toma de la ruta.

### Resultados · puerto 9081

| Método | Ruta | Operación | Éxito |
|---|---|---|---:|
| GET | `/api/resultados` | Lista resultados. Admite los filtros opcionales `estudianteId` y `oaId`. | 200 |
| GET | `/api/resultados/{id}` | Obtiene un resultado. | 200 |
| POST | `/api/resultados` | Crea un resultado. | 201 |
| PUT | `/api/resultados/{id}` | Actualiza un resultado. | 200 |
| DELETE | `/api/resultados/{id}` | Elimina un resultado. | 204 |

Si se envían ambos filtros, prevalece `estudianteId`, que se compara con `estudianteFicticioId`. En el cuerpo, los cinco campos son obligatorios. `estudianteFicticioId` y `oaId` deben ser enteros positivos, `puntaje` un entero mayor o igual a cero, `intentosUsados` un entero entre 1 y 5 inclusive y `fechaRegistro` un entero largo positivo.

### Objetivos · puerto 9082

| Método | Ruta | Operación | Éxito |
|---|---|---|---:|
| GET | `/api/objetivos` | Lista objetivos. | 200 |
| GET | `/api/objetivos/{id}` | Obtiene un objetivo. | 200 |
| POST | `/api/objetivos` | Crea un objetivo. | 201 |
| PUT | `/api/objetivos/{id}` | Actualiza un objetivo. | 200 |
| DELETE | `/api/objetivos/{id}` | Elimina un objetivo sin actividades asociadas. | 204 |

`asignaturaId` debe ser un entero positivo. `codigoMineduc` y `descripcion` son obligatorios y no pueden estar en blanco. `autorizado` es opcional. Al crear o actualizar, si se omite o llega como `null`, se guarda como `false`. Intentar eliminar un objetivo con actividades asociadas devuelve HTTP 400.

### Actividades · puerto 9082

| Método | Ruta | Operación | Éxito |
|---|---|---|---:|
| GET | `/api/actividades` | Lista actividades. Admite el filtro opcional `oaId`. | 200 |
| GET | `/api/actividades/{id}` | Obtiene una actividad. | 200 |
| POST | `/api/actividades` | Crea una actividad. | 201 |
| PUT | `/api/actividades/{id}` | Actualiza una actividad. | 200 |
| DELETE | `/api/actividades/{id}` | Elimina una actividad. | 204 |

`oaId` debe ser un entero positivo y corresponder a un objetivo existente para crear o actualizar una actividad. Un objetivo inexistente en el cuerpo devuelve HTTP 400. `titulo`, `tipoDesafio`, `pregunta` y `respuestaCorrecta` son obligatorios y no pueden estar en blanco. `alternativaIncorrecta1`, `alternativaIncorrecta2` y `alternativaIncorrecta3` son opcionales. Al crear o actualizar, se guarda una cadena vacía por cada alternativa omitida o enviada como `null`.

### Errores

- **400** si el cuerpo JSON es ilegible, falla una validación del DTO o se infringe una regla de negocio.
- **404** si el recurso identificado en la ruta no existe al consultar, actualizar o eliminar.

Los manejadores devuelven los campos `status` y `mensaje`. Los errores de validación del DTO incluyen además el mapa `errores` por campo. Una eliminación exitosa responde **204** sin cuerpo.

## Clonar y ejecutar

Instala un JDK 17 y Git. Cada módulo incluye su Maven Wrapper (`mvnw`), que descarga Maven en su primera ejecución. Los ejemplos usan Bash o Git Bash en Windows.

Clona el repositorio:

```bash
git clone https://github.com/miguelpastenm-web/MPAZ-PRO-2-App.git
cd MPAZ-PRO-2-App/backend
```

### Variables de entorno

Copia `.env.example` a `.env` y ajusta los valores. `.env` está en `.gitignore` y no se sube al repositorio.

```bash
cp .env.example .env
```

| Variable | Uso |
|---|---|
| `DB_USER` | Usuario de aplicación de ambas bases (por defecto `mpaz`). |
| `DB_PASSWORD` | Clave de ese usuario. |
| `DB_ROOT_PASSWORD` | Clave del usuario `root` de MySQL. |

Docker Compose lee `.env` de la raíz automáticamente. Spring Boot no lo lee: si cambias `DB_USER` o `DB_PASSWORD`, expórtalos en la terminal antes de arrancar cada servicio (`export DB_USER=... DB_PASSWORD=...`). Opcionalmente, `DB_URL` reemplaza la URL JDBC del servicio.

### Levantar las bases de datos

Instala Docker con el plugin Compose. Desde la raíz del clon:

```bash
docker compose up -d
```

Comprueba que ambas estén en estado `healthy`:

```bash
docker compose ps
```

### Arrancar los servicios

Con las bases arriba, abre dos terminales y ejecuta un servicio en cada una:

```bash
cd ms-resultados
./mvnw spring-boot:run
```

```bash
cd ms-contenidos
./mvnw spring-boot:run
```

En Windows con PowerShell o CMD, usa `mvnw.cmd` en lugar de `./mvnw`.

### Ver los datos

Con la consola de MySQL dentro del contenedor (usa la clave de `DB_PASSWORD`; el valor por defecto está en `docker-compose.yml`):

```bash
docker exec -it mpaz-db-resultados mysql -umpaz -p resultadosdb -e "SELECT * FROM resultados_prueba;"
docker exec -it mpaz-db-contenidos mysql -umpaz -p contenidosdb -e "SELECT * FROM objetivos_aprendizaje; SELECT * FROM actividades;"
```

Con DBeaver, crea una conexión MySQL por base:

| Servicio | Host | Puerto | Base |
|---|---|---:|---|
| `ms-resultados` | `localhost` | 3307 | `resultadosdb` |
| `ms-contenidos` | `localhost` | 3308 | `contenidosdb` |

Usuario y clave: `DB_USER` y `DB_PASSWORD`. Si DBeaver informa `Public Key Retrieval is not allowed`, define en la conexión la propiedad de driver `allowPublicKeyRetrieval=true`.

### Volver a H2

El perfil `h2` usa la base H2 en archivo y no necesita Docker:

```bash
cd ms-resultados
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

```bash
cd ms-contenidos
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

### Detener o borrar las bases

```bash
docker compose down
```

Detiene y elimina los contenedores, pero **conserva los datos** porque los volúmenes siguen existiendo. El siguiente `docker compose up -d` los recupera.

```bash
docker compose down -v
```

Además elimina los volúmenes (`resultados-data` y `contenidos-data`): **borra todos los datos** de ambas bases y no se puede deshacer.

### Probar los endpoints

Con las bases y ambos servicios en marcha, crea un objetivo y sustituye `OA_ID=1` por el `id` devuelto (también si ya había registros en la base). Usa ese valor para crear y filtrar la actividad y el resultado:

```bash
curl -i -X POST http://localhost:9082/api/objetivos \
  -H 'Content-Type: application/json' \
  -d '{"asignaturaId":1,"codigoMineduc":"LE02 OA 01","descripcion":"Leer palabras","autorizado":true}'

OA_ID=1
curl -i -X POST http://localhost:9082/api/actividades \
  -H 'Content-Type: application/json' \
  -d "{\"oaId\":$OA_ID,\"titulo\":\"Lectura\",\"tipoDesafio\":\"opcion\",\"pregunta\":\"¿Qué palabra ves?\",\"respuestaCorrecta\":\"casa\"}"

curl -i -X POST http://localhost:9081/api/resultados \
  -H 'Content-Type: application/json' \
  -d "{\"estudianteFicticioId\":1,\"oaId\":$OA_ID,\"puntaje\":80,\"intentosUsados\":1,\"fechaRegistro\":1700000000000}"

curl -i "http://localhost:9082/api/objetivos/$OA_ID"
curl -i "http://localhost:9082/api/actividades?oaId=$OA_ID"
curl -i "http://localhost:9081/api/resultados?estudianteId=1"
curl -i -X DELETE "http://localhost:9082/api/objetivos/$OA_ID"
```

Las creaciones deben responder 201 y las consultas 200. El último comando comprueba que el objetivo todavía tiene una actividad asociada y debe responder 400.

### Ejecutar los tests

Desde la raíz del clon, ejecuta las pruebas de cada módulo con su propio directorio de trabajo:

```bash
(cd ms-resultados && ./mvnw test)
(cd ms-contenidos && ./mvnw test)
```

### Conectar Android

Desde el emulador de Android Studio, `10.0.2.2` apunta al equipo anfitrión donde se ejecuta el backend. Configura estas URL base en la app:

- Resultados · `http://10.0.2.2:9081/`
- Contenidos · `http://10.0.2.2:9082/`

El manifiesto Android debe declarar el permiso `android.permission.INTERNET`. Para desarrollo local, la configuración de red de la app debe permitir HTTP sin cifrar hacia el backend, por ejemplo, con `android:usesCleartextTraffic="true"` en el manifiesto de depuración.
