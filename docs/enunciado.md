# Taller Práctico Final — "Holocrón Galáctico": Investiga, Diseña y Construye
## Programación para Dispositivos Móviles — Universidad de Caldas
**Facultad de Ingeniería** · Cierre de las Unidades 2 y 3
**Modalidad:** individual · **Nivel:** integrador · **Tiempo estimado:** ~12 horas (2 semanas de trabajo independiente)
**API obligatoria:** SWAPI — The Star Wars API (`https://swapi.dev/api/`)

> **Créditos y tiempo de trabajo independiente:** el curso tiene 3 créditos. Bajo la norma de la Universidad de Caldas (1 crédito ≈ 48 horas de trabajo académico/semestre, en proporción aproximada 1:2 entre horas de acompañamiento directo y horas de trabajo autónomo), cada semana implica ~3 horas de clase presencial y **~6 horas de trabajo independiente**. Este taller está pensado para **dos semanas** de trabajo independiente (~12 horas). Lo que construyas aquí sirve directamente como base del proyecto final "Star Wars Universe Explorer" (`Validacion_StarWars_Guia.pdf`).

---

## 1. Propósito

Hasta ahora cada taller trabajó una pieza aislada: Kotlin, Compose, navegación, MVVM, Retrofit, Coroutines. En el trabajo profesional esas piezas nunca aparecen solas. Este taller te pide dos cosas:

1. **Investigar** (con fuentes oficiales) los conceptos de arquitectura que sostienen una app moderna de Android, y explicarlos con tus propias palabras.
2. **Aplicar** lo investigado construyendo una app real que consume una API pública, con capas bien separadas, estados de UI completos, navegación con parámetros y peticiones concurrentes con coroutines.

**Alcance:** todo lo visto en clase **hasta APIs y Coroutines**. **No se usa Room ni ninguna persistencia local**: los datos viven en memoria (en el `ViewModel`) mientras la app está abierta.

---

## 2. Resultado esperado (lo que debe existir al final)

Una app Android en **Kotlin + Jetpack Compose + MVVM** llamada **Holocrón Galáctico** con 4 pantallas:

| # | Pantalla | Qué muestra | Endpoint(s) |
|---|---|---|---|
| 1 | **Home** | Título, 2 botones: "Personajes" y "Películas" | — |
| 2 | **Lista de personajes** | Nombre y género de cada personaje, barra de búsqueda, botón "Cargar más" (paginación) | `people/?page={n}` y `people/?search={texto}` |
| 3 | **Detalle de personaje** | Altura, peso, año de nacimiento, género, **nombre del planeta natal** y **títulos de sus películas** | `people/{id}/` + `planets/{id}/` + `films/{id}/` (en paralelo) |
| 4 | **Lista de películas** | Episodio, título, director y fecha de estreno, **ordenadas por número de episodio** | `films/` |

Todas las pantallas que consumen red muestran los **3 estados**: `Loading`, `Success` y `Error` (con botón "Reintentar"). Además, la lista de personajes debe mostrar un **estado vacío** cuando una búsqueda no arroja resultados.

---

## 3. La API: por qué SWAPI y qué debes saber de ella

### 3.1 Por qué SWAPI

- **Pública y sin autenticación:** no requiere API key ni registro (cero fricción de configuración).
- **Estable y con datos fijos:** el catálogo no cambia, así que tus capturas y pruebas son reproducibles.
- **Relacional:** un personaje referencia su planeta y sus películas mediante **URLs**. Esto obliga a hacer varias peticiones y combinarlas, que es justo donde las coroutines brillan.
- **Paginada y con búsqueda en servidor:** permite practicar `@Query`, paginación y estados vacíos.
- **Tiene "datos sucios" reales:** valores `"unknown"`, `"n/a"` y números con coma (`"1,358"`) llegan como texto. Aprender a limpiarlos en la capa correcta es parte del ejercicio.

> Datos verificados por el docente contra la API en vivo (noviembre de 2026): `people` tiene **82** personajes en páginas de **10**; `films` tiene **6** películas; la respuesta de búsqueda vacía es `{"count":0,"next":null,"previous":null,"results":[]}`.

### 3.2 Endpoints que usarás

| Endpoint | Uso | Ejemplo |
|---|---|---|
| `GET people/?page={n}` | Lista paginada de personajes | `https://swapi.dev/api/people/?page=2` |
| `GET people/?search={texto}` | Búsqueda por nombre (en el servidor) | `https://swapi.dev/api/people/?search=sky` → Luke, Anakin, Shmi |
| `GET people/{id}/` | Detalle de un personaje | `https://swapi.dev/api/people/1/` |
| `GET planets/{id}/` | Planeta natal | `https://swapi.dev/api/planets/1/` → Tatooine |
| `GET films/` | Lista de películas | `https://swapi.dev/api/films/` |
| `GET films/{id}/` | Detalle de una película | `https://swapi.dev/api/films/1/` |

Estructura de una respuesta de lista (todas las listas de SWAPI tienen esta forma):

```json
{
  "count": 82,
  "next": "https://swapi.dev/api/people/?page=2",
  "previous": null,
  "results": [ { "name": "Luke Skywalker", "height": "172", "mass": "77", "...": "...",
                 "homeworld": "https://swapi.dev/api/planets/1/",
                 "films": ["https://swapi.dev/api/films/1/", "https://swapi.dev/api/films/2/"],
                 "url": "https://swapi.dev/api/people/1/" } ]
}
```

### 3.3 Trampas reales de esta API (léelas antes de programar)

| Trampa | Ejemplo real | Qué debes hacer |
|---|---|---|
| Los números llegan como **texto** | `"height": "172"` | Declara `String` en el DTO y convierte en el mapper |
| Valores desconocidos | Tarkin: `"mass": "unknown"`; Estrella de la Muerte: `"max_atmosphering_speed": "n/a"` | Convierte a `null` en el mapper y muestra "Desconocido" en la UI |
| Números con separador de miles | Jabba: `"mass": "1,358"` | Quita la coma antes de `toDoubleOrNull()` |
| **El JSON no trae `id`** | Solo trae `"url": "https://swapi.dev/api/people/1/"` | Extrae el id de la URL: `url.trimEnd('/').substringAfterLast('/').toInt()` |
| **Los ids NO son consecutivos** | `people/17/` responde **404** | Nunca uses la posición en la lista como id |
| Página inexistente | `people/?page=99` responde **404** | Usa `next == null` para saber que no hay más páginas |
| Las películas no vienen en orden de episodio | `films/` devuelve episodio 4, 5, 6, 1, 2, 3 | Ordena por `episode_id` en el `ViewModel` o el `Repository`, no en el Composable |
| Las relaciones son URLs completas | `"homeworld": "https://swapi.dev/api/planets/1/"` | Extrae el id o usa `@Url` de Retrofit |

### 3.4 Plan B si SWAPI no responde

Si `swapi.dev` falla durante tu desarrollo (ocurre ocasionalmente), puedes usar el espejo **`https://swapi.py4e.com/api/`**, que tiene **la misma estructura JSON** (verificado). Solo cambia la `baseUrl`. Ten en cuenta que el espejo incluye una 7.ª película. Si lo usas, indícalo en tu `README.md`. Gracias a la arquitectura en capas, el cambio debe tocar **una sola línea** de tu código: si tienes que cambiar más, tu arquitectura tiene un problema.

---

## 4. Glosario de arquitectura y componentes

Estas definiciones son tu punto de partida. En la Parte 1 (investigación) deberás **ampliarlas con fuentes oficiales y ejemplos de tu propio código**.

### 4.1 Conceptos de arquitectura

| Concepto | Definición |
|---|---|
| **Arquitectura de software** | Forma en que se organizan las partes de una aplicación y las reglas sobre cómo se comunican. Su objetivo es que el código sea fácil de entender, probar y cambiar. |
| **Separación de responsabilidades** | Principio según el cual cada clase tiene **una sola razón para cambiar**. Ejemplo: si cambia la URL de la API, solo debe cambiar la capa de datos, nunca un Composable. |
| **Arquitectura en capas** | Organización del código en niveles con dependencias en **una sola dirección**: UI → Datos. La capa de datos nunca conoce a la UI. Google recomienda como mínimo una **capa de UI** y una **capa de datos** (y opcionalmente una de dominio). |
| **MVVM (Model–View–ViewModel)** | Patrón de la capa de UI. **Model:** los datos y la lógica para obtenerlos (Repository y modelos). **View:** los Composables, que solo dibujan el estado y reportan eventos. **ViewModel:** guarda el estado de la pantalla, sobrevive a la rotación y traduce eventos del usuario en llamadas al Model. |
| **Flujo de datos unidireccional (UDF)** | El **estado baja** (ViewModel → View) y los **eventos suben** (View → ViewModel). La View nunca modifica el estado directamente: llama a una función pública del ViewModel. |
| **Fuente única de verdad (SSOT)** | Cada dato tiene **un solo dueño** que puede modificarlo. En este taller, el dueño del estado de cada pantalla es su `ViewModel`. |
| **Inyección de dependencias (manual)** | Una clase **recibe** sus dependencias por el constructor en lugar de crearlas por dentro. Ejemplo: `PersonajesViewModel(repository)` en vez de crear Retrofit dentro del ViewModel. Permite cambiar implementaciones (p. ej., un repositorio falso en pruebas). |

### 4.2 Componentes (las piezas que vas a construir)

| Componente | Capa | Responsabilidad | Lo que **NO** debe hacer |
|---|---|---|---|
| **DTO** (*Data Transfer Object*) | Datos | Clase que refleja **exactamente** el JSON de la API (nombres de campo y tipos, incluso si son `String` "sucios"). | Contener lógica o usarse directamente en la UI. |
| **ApiService** (interfaz Retrofit) | Datos | Declara los endpoints con `@GET`, `@Path`, `@Query`, `@Url`, como funciones `suspend`. | Manejar errores o transformar datos. |
| **RetrofitClient** | Datos | Construye **una sola instancia** de Retrofit (`baseUrl`, convertidor Gson). | Crearse de nuevo en cada petición. |
| **Mapper** | Datos | Función que convierte DTO → modelo de dominio: limpia `"unknown"`, `"1,358"`, extrae el id de la URL. | Llamar a la red. |
| **Modelo de dominio** | Datos/Dominio | Clase limpia y tipada que usa la app (`Personaje(id: Int, alturaCm: Int?, ...)`). | Depender de Retrofit o Gson. |
| **Repository** | Datos | **Única puerta de entrada a los datos.** Llama al ApiService, aplica el mapper, captura excepciones y devuelve `Result<T>`. Combina peticiones (p. ej., personaje + planeta + películas). | Conocer Compose, `Context` o el `ViewModel`. |
| **AppContainer** | Transversal | Objeto que crea y comparte las dependencias (RetrofitClient → ApiService → Repository). Es la inyección de dependencias manual. | Contener lógica de negocio. |
| **UiState** (`sealed interface`) | UI | Describe **todo** lo que la pantalla puede mostrar: `Loading`, `Success(datos)`, `Error(mensaje)`, `Empty`. | Contener DTOs. |
| **ViewModel** | UI | Mantiene el `UiState` en un `MutableStateFlow` privado y lo expone como `StateFlow` de solo lectura. Lanza coroutines con `viewModelScope`. | Recibir un `Context`, referenciar Composables o exponer `MutableStateFlow`. |
| **ViewModelFactory** | UI | Le dice a Android **cómo** construir un ViewModel que recibe parámetros en el constructor (el Repository). | — |
| **Screen (Composable)** | UI | Observa el estado con `collectAsStateWithLifecycle()`, dibuja según el estado y envía eventos al ViewModel. | Llamar a Retrofit, ordenar/filtrar datos o lanzar coroutines de red. |
| **NavHost / rutas** | UI | Define las pantallas y cómo se navega entre ellas, pasando **solo el id** como argumento (`detalle/{id}`). | Pasar objetos completos entre pantallas. |

### 4.3 Componentes de Coroutines que usarás

| Elemento | Definición breve |
|---|---|
| `suspend fun` | Función que puede **pausarse** sin bloquear el hilo (p. ej., mientras espera la red) y reanudarse después. |
| `viewModelScope` | Alcance de coroutines ligado al ViewModel: todas sus coroutines **se cancelan solas** cuando el ViewModel se destruye. |
| `launch` | Inicia una coroutine que **no devuelve** resultado ("haz esto"). |
| `async` / `await` | Inicia una coroutine que **sí devuelve** un resultado futuro (`Deferred<T>`); `await()` espera ese resultado. Varias `async` corren **en paralelo**. |
| `coroutineScope { }` | Crea un sub-alcance que espera a todas sus coroutines hijas; si una falla, cancela a las demás (**concurrencia estructurada**). |
| `Dispatchers.IO` | Grupo de hilos para operaciones de entrada/salida (red, archivos). Las funciones `suspend` de Retrofit ya ejecutan la petición fuera del hilo principal, por eso no necesitas envolverlas en `withContext(Dispatchers.IO)`. |
| `Job` | Referencia a una coroutine en ejecución; permite cancelarla (`job.cancel()`). |
| `CancellationException` | Excepción con la que se cancela una coroutine. **Siempre se relanza**, nunca se muestra como error al usuario. |

### 4.4 Diagrama de la arquitectura que debes implementar

```
┌──────────────────────────── CAPA DE UI ─────────────────────────────┐
│                                                                     │
│  PersonajesScreen  ──eventos──▶  PersonajesViewModel                │
│  (Composable)      ◀──estado───  (StateFlow<PersonajesUiState>)     │
│                                          │                          │
└──────────────────────────────────────────┼──────────────────────────┘
                                           │ suspend fun / Result<T>
┌──────────────────────────── CAPA DE DATOS ┼─────────────────────────┐
│                                          ▼                          │
│                              StarWarsRepository                     │
│                         (try/catch + mappers + async)               │
│                                          │                          │
│                     ┌────────────────────┴───────────────┐          │
│                     ▼                                    ▼          │
│              StarWarsApiService                      Mappers        │
│              (Retrofit, DTOs)                   (DTO → Dominio)     │
│                     │                                               │
└─────────────────────┼───────────────────────────────────────────────┘
                      ▼
              https://swapi.dev/api/
```

**Regla de oro:** las flechas solo van hacia abajo. Si un archivo de `data/` importa algo de `ui/`, la arquitectura está rota.

### 4.5 Estructura de paquetes obligatoria

```
com.tunombre.holocron/
 ├── MainActivity.kt
 ├── HolocronApp.kt                      (Application: crea el AppContainer)
 ├── di/
 │    └── AppContainer.kt
 ├── data/
 │    ├── remote/
 │    │    ├── RetrofitClient.kt
 │    │    ├── StarWarsApiService.kt
 │    │    └── dto/
 │    │         ├── PageDto.kt
 │    │         ├── PersonajeDto.kt
 │    │         ├── PlanetaDto.kt
 │    │         └── PeliculaDto.kt
 │    ├── mapper/
 │    │    └── StarWarsMappers.kt
 │    ├── model/
 │    │    ├── Personaje.kt
 │    │    ├── DetallePersonaje.kt
 │    │    └── Pelicula.kt
 │    └── repository/
 │         └── StarWarsRepository.kt
 └── ui/
      ├── navigation/
      │    └── HolocronNavHost.kt
      ├── home/
      │    └── HomeScreen.kt
      ├── personajes/
      │    ├── PersonajesScreen.kt
      │    ├── PersonajesViewModel.kt
      │    └── PersonajesUiState.kt
      ├── detalle/
      │    ├── DetalleScreen.kt
      │    ├── DetalleViewModel.kt
      │    └── DetalleUiState.kt
      ├── peliculas/
      │    ├── PeliculasScreen.kt
      │    ├── PeliculasViewModel.kt
      │    └── PeliculasUiState.kt
      └── components/
           └── EstadosComunes.kt          (LoadingView, ErrorView, EmptyView)
```

---

## 5. Cómo trabajar este taller

- El taller tiene **7 partes**. Cada parte tiene micro-pasos con **Qué hacer**, **Checkpoint** (criterio para avanzar) y, cuando aplica, **Evidencia**.
- **Regla:** no avances si el checkpoint no se cumple.
- Haz un **commit de Git** al terminar cada parte con el mensaje `Parte N: <descripción>` (si no usas Git, guarda una copia `.zip` por parte). El historial de commits es evidencia de trabajo progresivo.
- Puedes usar documentación oficial, tus talleres anteriores y asistentes de IA **para investigar**, pero todo lo que entregues debe estar **explicado con tus palabras** y lo deberás defender en la sustentación (sección 12). Si no puedes explicar una línea de tu código, esa parte no puntúa.

### Cronograma sugerido

| Semana | Partes | Horas aprox. |
|---|---|---|
| Semana 1 | Parte 1 (investigación), Parte 2 (contrato de la API), Parte 3 (capa de datos) | ~6 h |
| Semana 2 | Parte 4 (ViewModels), Parte 5 (UI y navegación), Parte 6 (pruebas de robustez), Parte 7 (bonus opcional) | ~6 h |

---

## Parte 1 — Investigación dirigida (2.5 horas aprox.) · Entregable: `INVESTIGACION.md`

Antes de escribir código, investiga los siguientes 6 temas. Para cada uno responde **todas** las preguntas, en **máximo 250 palabras por tema**, con tus palabras (no copies y pegues).

**Fuentes obligatorias (como mínimo una por tema):**
- Guía de arquitectura de apps de Android: `https://developer.android.com/topic/architecture`
- Capa de UI y estados: `https://developer.android.com/topic/architecture/ui-layer`
- Capa de datos: `https://developer.android.com/topic/architecture/data-layer`
- Coroutines en Android: `https://developer.android.com/kotlin/coroutines`
- Buenas prácticas de coroutines: `https://developer.android.com/kotlin/coroutines/coroutines-best-practices`
- Composición y concurrencia (Kotlin): `https://kotlinlang.org/docs/composing-suspending-functions.html`
- Retrofit: `https://square.github.io/retrofit/`

Al final de cada tema escribe la sección **"Fuentes"** con las URLs que usaste.

### Tema 1 — Arquitectura recomendada por Google
1. ¿Cuáles son las capas que recomienda Google y qué responsabilidad tiene cada una?
2. ¿Qué significa que la capa de datos sea la "fuente única de verdad"?
3. Dibuja (texto o imagen) cómo se ubican tus clases del Holocrón en esas capas.

### Tema 2 — MVVM y Flujo de Datos Unidireccional
1. Define Model, View y ViewModel en el contexto de Jetpack Compose (no de XML).
2. ¿Por qué el ViewModel expone `StateFlow` y no `MutableStateFlow`? ¿Qué podría salir mal si la View pudiera escribir el estado?
3. ¿Por qué el estado de la pantalla sobrevive a una rotación si vive en el ViewModel y no en el Composable?

### Tema 3 — Patrón Repository, DTO y Mapper
1. ¿Qué problema resuelve el Repository? ¿Qué pasaría con tus ViewModels si mañana la API cambia de SWAPI a otra con distinto JSON?
2. ¿Qué diferencia hay entre un DTO y un modelo de dominio? Usa como ejemplo el campo `mass` de SWAPI (`"77"`, `"unknown"`, `"1,358"`).
3. ¿En qué capa debe ocurrir la limpieza de esos datos y por qué no en el Composable?

### Tema 4 — Modelado de estados de UI
1. ¿Por qué se usa una `sealed interface` (o `sealed class`) para el `UiState` y no varios `Boolean` como `isLoading`, `hasError`?
2. Lista todos los estados posibles de tu pantalla de lista de personajes (pista: hay más de 3 si consideras la búsqueda vacía y la paginación).
3. ¿Qué es un "estado imposible" y cómo lo evita la `sealed interface`?

### Tema 5 — Coroutines: concurrencia estructurada y peticiones en paralelo
1. ¿Qué es la concurrencia estructurada? ¿Qué papel cumplen `viewModelScope` y `coroutineScope { }`?
2. Diferencia entre `launch` y `async`. ¿Cuándo usarías cada una?
3. El detalle de Luke requiere: 1 petición del personaje, 1 del planeta y 4 de películas. Si cada petición tarda ~300 ms, estima el tiempo total **en secuencia** y **en paralelo** (después de obtener el personaje). Justifica.
4. ¿Por qué se debe relanzar `CancellationException` en un `catch`?

### Tema 6 — Manejo de errores en red
1. Diferencia entre `IOException` (p. ej., `UnknownHostException`, `SocketTimeoutException`) y `HttpException` (p. ej., 404). ¿Cuál ocurre si pides `people/17/`? ¿Y si no hay internet?
2. ¿Qué ventaja tiene que el Repository devuelva `Result<T>` en lugar de lanzar excepciones al ViewModel?
3. Propón un mensaje para el usuario (en español, sin términos técnicos) para cada uno de estos casos: sin internet, recurso no encontrado, error del servidor (5xx).

**Checkpoint 1:** `INVESTIGACION.md` tiene los 6 temas, todas las preguntas respondidas, ninguna supera 250 palabras y cada tema cita al menos una fuente oficial.

---

## Parte 2 — Conocer el contrato de la API (1 hora aprox.) · Entregable: sección en `README.md`

### Paso 2.1 — Explora en el navegador
**Qué hacer:** abre en el navegador (o en Postman/Insomnia) estas URLs y obsérvalas con calma:
- `https://swapi.dev/api/people/`
- `https://swapi.dev/api/people/?page=9`
- `https://swapi.dev/api/people/?search=sky`
- `https://swapi.dev/api/people/?search=xyz`
- `https://swapi.dev/api/people/1/`
- `https://swapi.dev/api/people/17/`
- `https://swapi.dev/api/films/`

### Paso 2.2 — Documenta el contrato
**Qué hacer:** en tu `README.md` crea la sección **"Contrato de la API"** con:
1. Una tabla con los campos de `people` que vas a usar, su tipo en el JSON y el tipo que tendrán en tu modelo de dominio. Ejemplo de fila: `mass | String ("77", "unknown", "1,358") | Double?`.
2. Qué devuelve `people/?page=9` en el campo `next` y qué significa para tu paginación.
3. Qué código HTTP devuelve `people/17/` y qué conclusión sacas sobre los ids.
4. En qué orden llegan las películas de `films/` y en qué orden las mostrarás.

**Checkpoint 2:** la sección existe y responde los 4 puntos con datos **observados** (no supuestos). **Evidencia:** captura del navegador de `people/17/` y de `people/?search=xyz`.

---

## Parte 3 — Capa de datos (2.5 horas aprox.)

### Paso 3.1 — Proyecto y dependencias
**Qué hacer:** crea el proyecto `Holocron` (Empty Activity con Compose, Kotlin, minSdk 26). En `AndroidManifest.xml` agrega **fuera** de `<application>`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

Agrega en el `build.gradle.kts` del módulo `:app` (usa en todas las `androidx.lifecycle` **la misma versión**):

```kotlin
implementation("com.squareup.retrofit2:retrofit:2.11.0")
implementation("com.squareup.retrofit2:converter-gson:2.11.0")
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
implementation("androidx.navigation:navigation-compose:2.7.7")
```

Crea **todos los paquetes** de la sección 4.5 (aunque estén vacíos).

**Checkpoint 3.1:** Gradle sincroniza, la app corre y la estructura de paquetes existe.

### Paso 3.2 — DTOs (reflejo exacto del JSON)
**Qué hacer:** crea los DTOs. Todos los números de SWAPI se declaran como `String` porque así llegan. Usa `@SerializedName` cuando el nombre en Kotlin sea distinto al del JSON.

```kotlin
data class PageDto<T>(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<T>
)

data class PersonajeDto(
    val name: String,
    val height: String,
    val mass: String,
    @SerializedName("birth_year") val birthYear: String,
    val gender: String,
    val homeworld: String,
    val films: List<String>,
    val url: String
)
```

Crea tú mismo `PlanetaDto` (`name`, `climate`, `population`, `url`) y `PeliculaDto` (`title`, `episode_id`, `director`, `release_date`, `url`) siguiendo el mismo estilo. Recuerda que `episode_id` y `release_date` llevan guion bajo en el JSON: necesitan `@SerializedName`, y `episode_id` llega como número (`Int`), no como texto.

**Checkpoint 3.2:** los 4 DTOs compilan y cada nombre de campo coincide con el JSON que observaste en la Parte 2.

### Paso 3.3 — ApiService y RetrofitClient
**Qué hacer:** declara los endpoints. Fíjate en la barra final de cada ruta: SWAPI la usa en todas sus URLs.

```kotlin
interface StarWarsApiService {
    @GET("people/")
    suspend fun getPersonajes(@Query("page") page: Int): PageDto<PersonajeDto>

    @GET("people/")
    suspend fun buscarPersonajes(@Query("search") texto: String): PageDto<PersonajeDto>

    @GET("people/{id}/")
    suspend fun getPersonaje(@Path("id") id: Int): PersonajeDto

    // TODO: getPlaneta(id), getPeliculas() y getPelicula(id)
}

object RetrofitClient {
    private const val BASE_URL = "https://swapi.dev/api/"

    val api: StarWarsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StarWarsApiService::class.java)
    }
}
```

**Checkpoint 3.3:** la interfaz tiene los 6 endpoints de la tabla 3.2 y la `BASE_URL` termina en `/`.

### Paso 3.4 — Modelos de dominio y mappers
**Qué hacer:** crea los modelos limpios que usará la app (nota los tipos: aquí ya no hay `String` "sucios"):

```kotlin
data class Personaje(val id: Int, val nombre: String, val genero: String)

data class PaginaPersonajes(val personajes: List<Personaje>, val hayMas: Boolean)

data class DetallePersonaje(
    val id: Int,
    val nombre: String,
    val alturaCm: Int?,
    val masaKg: Double?,
    val anioNacimiento: String,
    val genero: String,
    val planetaNatal: String,
    val peliculas: List<String>
)

data class Pelicula(
    val id: Int,
    val episodio: Int,
    val titulo: String,
    val director: String,
    val fechaEstreno: String
)
```

En `StarWarsMappers.kt` implementa las funciones de conversión. Te damos las utilidades; **tú completas los mappers**:

```kotlin
fun String.idDesdeUrl(): Int = trimEnd('/').substringAfterLast('/').toInt()

fun String.aDoubleONull(): Double? = replace(",", "").toDoubleOrNull()

fun PersonajeDto.toPersonaje(): Personaje = TODO()

fun PageDto<PersonajeDto>.toPaginaPersonajes(): PaginaPersonajes = TODO()   // hayMas = next != null

fun PersonajeDto.toDetalle(planeta: String, peliculas: List<String>): DetallePersonaje = TODO()

fun PeliculaDto.toPelicula(): Pelicula = TODO()
```

**Checkpoint 3.4:** escribe en un `main()` temporal (o en una prueba) estas verificaciones y confirma el resultado esperado:

| Entrada | Función | Resultado esperado |
|---|---|---|
| `"https://swapi.dev/api/people/1/"` | `idDesdeUrl()` | `1` |
| `"https://swapi.dev/api/planets/10/"` | `idDesdeUrl()` | `10` |
| `"1,358"` | `aDoubleONull()` | `1358.0` |
| `"unknown"` | `aDoubleONull()` | `null` |

### Paso 3.5 — Repository con `Result` y peticiones en paralelo
**Qué hacer:** el Repository es la **única** clase que habla con el `ApiService`. Todas sus funciones públicas son `suspend` y devuelven `Result<T>`. Usa esta función auxiliar para no repetir `try/catch`:

```kotlin
class StarWarsRepository(private val api: StarWarsApiService) {

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Holocron", "Fallo de red: ${e::class.simpleName}", e)
            Result.failure(e)
        }

    suspend fun obtenerPersonajes(pagina: Int): Result<PaginaPersonajes> = safeCall {
        Log.d("Holocron", "GET people/?page=$pagina")
        api.getPersonajes(pagina).toPaginaPersonajes()
    }

    suspend fun obtenerDetalle(id: Int): Result<DetallePersonaje> = safeCall {
        val inicio = System.currentTimeMillis()
        val dto = api.getPersonaje(id)
        coroutineScope {
            val planeta = async { api.getPlaneta(dto.homeworld.idDesdeUrl()) }
            val peliculas = dto.films.map { url -> async { api.getPelicula(url.idDesdeUrl()) } }
            val detalle = dto.toDetalle(
                planeta = planeta.await().name,
                peliculas = peliculas.awaitAll().map { it.title }
            )
            Log.d("Holocron", "Detalle $id en ${System.currentTimeMillis() - inicio} ms")
            detalle
        }
    }

    // TODO: buscarPersonajes(texto): Result<List<Personaje>>
    // TODO: obtenerPeliculas(): Result<List<Pelicula>>  -> ordenadas por episodio
}
```

Imports clave: `kotlinx.coroutines.CancellationException`, `kotlinx.coroutines.async`, `kotlinx.coroutines.awaitAll`, `kotlinx.coroutines.coroutineScope`.

**Checkpoint 3.5:** el Repository compila con las 4 funciones públicas, ninguna lanza excepciones hacia afuera (todas devuelven `Result`) y `obtenerPeliculas()` devuelve la lista ordenada por `episodio`.

### Paso 3.6 — AppContainer (inyección de dependencias manual)
**Qué hacer:** crea el contenedor y la clase `Application` que lo instancia una sola vez:

```kotlin
class AppContainer {
    val repository: StarWarsRepository by lazy { StarWarsRepository(RetrofitClient.api) }
}

class HolocronApp : Application() {
    val container = AppContainer()
}
```

Registra la clase en el manifest: `<application android:name=".HolocronApp" ... >`.

**Checkpoint 3.6 (final de la Parte 3):** la app arranca sin crash con `HolocronApp` registrada. Haz el commit `Parte 3: capa de datos`.

---

## Parte 4 — ViewModels y estados de UI (2 horas aprox.)

### Paso 4.1 — Traducir errores técnicos a mensajes para el usuario
**Qué hacer:** en `ui/components/EstadosComunes.kt` (o un archivo `ui/MensajesError.kt`) crea una función que convierta la excepción en un texto amable. Usa los mensajes que propusiste en el Tema 6 de tu investigación:

```kotlin
fun Throwable.aMensajeUsuario(): String = when (this) {
    is IOException -> "Sin conexión. Revisa tu internet e inténtalo de nuevo."
    is HttpException -> if (code() == 404) "No encontramos ese registro en el Holocrón." else "El servidor tuvo un problema (${code()})."
    else -> "Ocurrió un error inesperado."
}
```

**Checkpoint 4.1:** la función existe en la capa de UI (no en `data/`) y cubre los 3 casos.

### Paso 4.2 — `PersonajesViewModel` (lista + paginación + búsqueda)
**Qué hacer:** modela el estado con una `sealed interface`:

```kotlin
sealed interface PersonajesUiState {
    data object Loading : PersonajesUiState
    data class Success(
        val personajes: List<Personaje>,
        val hayMas: Boolean,
        val cargandoMas: Boolean = false,
        val errorPaginacion: String? = null
    ) : PersonajesUiState
    data class Empty(val consulta: String) : PersonajesUiState
    data class Error(val mensaje: String) : PersonajesUiState
}
```

Implementa el `ViewModel` con **exactamente** estas funciones públicas (la View solo puede llamar a estas):

| Función | Comportamiento esperado |
|---|---|
| `init { }` | Carga la página 1. |
| `cargarMas()` | Si el estado es `Success`, `hayMas == true` y **no** hay otra carga en curso (`cargandoMas == false`), pide la siguiente página y **concatena** los resultados a la lista actual. Si falla, **conserva la lista** y llena `errorPaginacion` (no pases a `Error` de pantalla completa). |
| `buscar(texto: String)` | Si `texto` está en blanco, vuelve a la lista paginada desde la página 1. Si no, emite `Loading`, llama a `buscarPersonajes(texto.trim())` y emite `Success(hayMas = false)` o `Empty(consulta)` si la lista llega vacía. |
| `reintentar()` | Repite la **última** operación que falló (lista o búsqueda). |

Esqueleto de partida:

```kotlin
class PersonajesViewModel(private val repository: StarWarsRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<PersonajesUiState>(PersonajesUiState.Loading)
    val uiState: StateFlow<PersonajesUiState> = _uiState.asStateFlow()

    private var paginaActual = 1
    private var ultimaConsulta = ""

    init { cargarPrimeraPagina() }

    private fun cargarPrimeraPagina() {
        viewModelScope.launch {
            _uiState.value = PersonajesUiState.Loading
            paginaActual = 1
            _uiState.value = repository.obtenerPersonajes(paginaActual).fold(
                onSuccess = { PersonajesUiState.Success(it.personajes, it.hayMas) },
                onFailure = { PersonajesUiState.Error(it.aMensajeUsuario()) }
            )
        }
    }

    fun cargarMas() { TODO() }
    fun buscar(texto: String) { TODO() }
    fun reintentar() { TODO() }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HolocronApp
                PersonajesViewModel(app.container.repository)
            }
        }
    }
}
```

**Checkpoint 4.2:** el ViewModel compila; `_uiState` es `private`; ninguna función recibe `Context` ni objetos de Compose.

### Paso 4.3 — `DetalleViewModel` (sin peticiones duplicadas)
**Qué hacer:** crea `DetalleUiState` con `Loading`, `Success(detalle: DetallePersonaje)` y `Error(mensaje)`. El ViewModel expone `fun cargar(id: Int)`.

**Requisito importante:** la pantalla llamará `cargar(id)` desde un `LaunchedEffect(id)`. Al rotar el teléfono, el Composable se recrea y el `LaunchedEffect` se ejecuta **otra vez**, pero el ViewModel sobrevive. Por eso `cargar(id)` debe **ignorar la llamada** si ya cargó (o está cargando) ese mismo `id`. Agrega también `reintentar()` que fuerce la recarga del último `id`.

**Checkpoint 4.3:** en Logcat, al rotar en la pantalla de detalle, **no** aparece un segundo `Detalle {id} en ... ms`.

### Paso 4.4 — `PeliculasViewModel`
**Qué hacer:** crea `PeliculasUiState` (`Loading`, `Success(peliculas)`, `Error(mensaje)`) y un ViewModel que cargue las películas en el `init` y tenga `reintentar()`. Recuerda: el orden por episodio lo garantiza el Repository; el ViewModel no reordena y el Composable tampoco.

**Checkpoint 4.4 (final de la Parte 4):** los 3 ViewModels compilan, cada uno con su `Factory`, y exponen solo `StateFlow`. Haz el commit `Parte 4: viewmodels`.

---

## Parte 5 — UI con Compose y navegación (2 horas aprox.)

### Paso 5.1 — Componentes reutilizables de estado
**Qué hacer:** en `ui/components/EstadosComunes.kt` crea 3 Composables que usarán **todas** las pantallas:
- `LoadingView()` — `CircularProgressIndicator` centrado.
- `ErrorView(mensaje: String, onReintentar: () -> Unit)` — mensaje + botón "Reintentar".
- `EmptyView(mensaje: String)` — texto centrado, p. ej. *"Ningún registro del Holocrón coincide con «xyz»"*.

**Checkpoint 5.1:** los 3 componentes tienen `@Preview` y se ven en el panel de vista previa.

### Paso 5.2 — Navegación
**Qué hacer:** en `HolocronNavHost.kt` define 4 rutas: `home`, `personajes`, `detalle/{id}` (argumento `NavType.IntType`) y `peliculas`. Desde la lista se navega con `navController.navigate("detalle/${personaje.id}")`. **Solo se pasa el id**, nunca el objeto completo. Todas las pantallas excepto Home tienen un botón "Volver" (`navController.popBackStack()`).

**Checkpoint 5.2:** puedes ir y volver entre las 4 pantallas sin crash.

### Paso 5.3 — Pantalla de personajes
**Qué hacer:** `PersonajesScreen` obtiene su ViewModel con `viewModel(factory = PersonajesViewModel.Factory)`, observa con `collectAsStateWithLifecycle()` y usa `when (state)` para dibujar cada estado. Requisitos:
1. Barra de búsqueda (`OutlinedTextField` + botón "Buscar") arriba de la lista. El texto escrito puede vivir en `rememberSaveable` (es estado de un elemento de UI), pero la búsqueda **la ejecuta el ViewModel** con `buscar(texto)`.
2. `LazyColumn` con `items(personajes, key = { it.id })`. Cada fila muestra nombre y género y es clicable.
3. Al final de la lista, si `hayMas`, un botón "Cargar más" (o un `CircularProgressIndicator` pequeño si `cargandoMas`). Si `errorPaginacion != null`, muestra el mensaje y el botón vuelve a intentar.
4. En `Empty`, muestra `EmptyView`. En `Error`, `ErrorView` con `viewModel::reintentar`.

**Checkpoint 5.3:** la lista carga, "Cargar más" agrega 10 personajes sin duplicar los anteriores, buscar `sky` muestra 3 resultados y buscar `xyz` muestra el estado vacío.

### Paso 5.4 — Pantalla de detalle
**Qué hacer:** `DetalleScreen(id: Int)` llama `LaunchedEffect(id) { viewModel.cargar(id) }` y muestra: nombre, altura (`"172 cm"` o `"Desconocido"`), peso (`"77 kg"` o `"Desconocido"`), año de nacimiento, género, planeta natal y la lista de títulos de películas.

**Checkpoint 5.4:** el detalle de Luke Skywalker muestra *Tatooine* y 4 películas; el de Wilhuff Tarkin muestra peso *Desconocido*; el de Jabba Desilijic Tiure muestra *1358.0 kg* (o *1.358 kg* si lo formateas).

### Paso 5.5 — Pantalla de películas y Home
**Qué hacer:** `PeliculasScreen` muestra una tarjeta por película con `Episodio N — Título`, director y fecha. `HomeScreen` tiene los dos botones de navegación. Aplica un tema visual oscuro con acentos amarillos (opcional, pero suma en la presentación).

**Checkpoint 5.5 (final de la Parte 5):** las películas aparecen en orden Episodio 1 → 6. Haz el commit `Parte 5: UI y navegación`.

---

## Parte 6 — Experimentos y pruebas de robustez (1.5 horas aprox.) · Entregable: `ANALISIS.md`

Para **cada** escenario documenta en `ANALISIS.md`: **(a)** qué esperabas, **(b)** qué pasó realmente (con captura), **(c)** si hubo un bug, cómo lo corregiste. No inventes resultados: si algo se comporta distinto a lo esperado, eso también es un hallazgo válido.

| # | Escenario | Cómo provocarlo | Resultado correcto |
|---|---|---|---|
| E1 | Sin internet desde el inicio | Activa modo avión **antes** de abrir la app y entra a Personajes | `ErrorView` con mensaje de conexión; al reactivar la red y pulsar "Reintentar", la lista carga |
| E2 | Se cae la red al paginar | Carga la lista, desactiva la red y pulsa "Cargar más" | La lista ya cargada **se conserva** y aparece `errorPaginacion` |
| E3 | Búsqueda sin resultados | Busca `xyz` | `EmptyView` con la consulta, sin crash ni pantalla en blanco |
| E4 | Recurso inexistente | Agrega temporalmente un botón en Home que navegue a `detalle/17` | Mensaje de "no encontrado" (404), sin crash. **Retira el botón antes de entregar** |
| E5 | Rotación durante la carga | Abre un detalle y rota el teléfono mientras ves el spinner | No se pierde el estado y en Logcat **no** se duplica la petición |
| E6 | Secuencial vs. paralelo | Ver abajo | Paralelo notablemente más rápido que secuencial |

### Experimento E6 — mide el beneficio de `async`
1. Crea **temporalmente** una función `obtenerDetalleSecuencial(id)` en el Repository que haga las mismas peticiones **una tras otra** (sin `async`: primero el planeta, luego cada película en un `for`).
2. Abre el detalle de **Luke Skywalker (id 1)** 3 veces con cada versión y anota los milisegundos que imprime Logcat.
3. Completa esta tabla en `ANALISIS.md`:

| Intento | Secuencial (ms) | Paralelo (ms) |
|---|---|---|
| 1 | | |
| 2 | | |
| 3 | | |
| **Promedio** | | |

4. Compara con la estimación que hiciste en el Tema 5 de la investigación. ¿Se acercó? ¿Por qué podría no coincidir exactamente?
5. **Elimina** la versión secuencial antes de entregar.

**Checkpoint 6 (final de la Parte 6):** los 6 escenarios están documentados con capturas. Haz el commit `Parte 6: robustez`.

---

## Parte 7 — Reto avanzado (bonus, +15 puntos, elige SOLO uno)

- **Opción A — Búsqueda en vivo con debounce:** elimina el botón "Buscar" y haz que la búsqueda se ejecute sola 500 ms después de que el usuario deja de escribir. Pista: guarda la consulta en un `MutableStateFlow<String>` del ViewModel y aplica `.debounce(500).distinctUntilChanged()` antes de llamar al Repository (investiga `flatMapLatest` para cancelar búsquedas viejas). Explica en `ANALISIS.md` cuántas peticiones se hacen al escribir "luke" con y sin debounce.
- **Opción B — Tercera sección: Planetas o Naves:** agrega la lista paginada de `planets/` (nombre, clima, población) o `starships/` (nombre, modelo, fabricante), con su propio `UiState`, ViewModel y botón en Home, reutilizando `LoadingView`, `ErrorView` y `EmptyView`. Debe manejar `"unknown"` en la población.
- **Opción C — Prueba unitaria del ViewModel:** crea una interfaz `StarWarsDataSource` que implemente tu Repository, y un `FakeRepository` que devuelva datos controlados (éxito, lista vacía y error). Escribe al menos 3 pruebas JUnit que verifiquen que `PersonajesViewModel` emite `Success`, `Empty` y `Error`. Requiere `kotlinx-coroutines-test` y `Dispatchers.setMain(...)`.
- **Opción D — Detalle con `SavedStateHandle`:** elimina el `LaunchedEffect` y haz que `DetalleViewModel` lea el `id` directamente de la ruta de navegación mediante `SavedStateHandle` (en la `Factory`, usa `createSavedStateHandle()`). Explica por qué esta solución elimina por diseño el problema de la petición duplicada del Paso 4.3.

---

## 8. Entregables

```
Holocron/
 ├── app/src/main/java/com/tunombre/holocron/...   (estructura de la sección 4.5)
 ├── README.md            (descripción, capturas de las 4 pantallas, "Contrato de la API", API usada: swapi.dev o espejo)
 ├── INVESTIGACION.md     (Parte 1: 6 temas con fuentes)
 ├── ANALISIS.md          (Parte 6: 6 escenarios + tabla E6; y bonus si aplica)
 └── screenshots/         (todas las capturas referenciadas en los .md)
```

- Entrega por **repositorio Git** (preferido, con los commits por parte) o `.zip` del proyecto **sin** la carpeta `build/`.
- Video corto (máx. 3 minutos) recorriendo la app: Home → Personajes → buscar → Cargar más → Detalle → Volver → Películas → modo avión → Reintentar.

---

## 9. Rúbrica (100 puntos + 15 de bonus)

| Criterio | Qué se evalúa | Puntos |
|---|---|---:|
| Investigación (`INVESTIGACION.md`) | Respuestas correctas, con palabras propias, conectadas al código del Holocrón y con fuentes oficiales | 20 |
| Contrato de la API (`README.md`) | Tabla de campos y tipos, paginación, 404 e ids, orden de películas, todo **observado** | 5 |
| Capa de datos | DTOs fieles al JSON, mappers que limpian `"unknown"`/`"1,358"` y extraen ids, Repository con `Result` y `CancellationException` relanzada, AppContainer | 20 |
| ViewModels y UiState | `sealed interface` por pantalla, `StateFlow` de solo lectura, paginación sin duplicados, búsqueda con estado vacío, reintentar, sin petición duplicada al rotar | 20 |
| UI y navegación | 4 pantallas funcionales, componentes de estado reutilizables, navegación con id, "Volver" en todas | 15 |
| Concurrencia | Detalle con `async`/`awaitAll` dentro de `coroutineScope` y experimento E6 medido y explicado | 10 |
| Robustez (`ANALISIS.md`) | Escenarios E1–E5 probados, documentados con captura y corregidos | 10 |
| **Bonus** (Parte 7) | Una opción completa y explicada | +15 |

**Penalizaciones (se aplican sobre el total):**
- Llamadas a Retrofit, `try/catch` de red u ordenamiento de datos dentro de un Composable: **el criterio "Capa de datos" vale 0**, aunque funcione.
- Un ViewModel que expone `MutableStateFlow` públicamente: **−5** por cada uno.
- Usar la posición de la lista como id del personaje: **−5**.
- `!!` en el código entregado: **−2** por cada uno (máx. −10).
- El proyecto no compila: **la nota de la parte de código es 0** (solo se califican los `.md`).

---

## 10. Lista de verificación antes de entregar

- [ ] El proyecto compila y corre en un emulador limpio (desinstala y reinstala antes de probar).
- [ ] La estructura de paquetes coincide con la sección 4.5.
- [ ] Permiso `INTERNET` declarado; `BASE_URL` termina en `/`.
- [ ] Ningún archivo de `data/` importa algo de `ui/`.
- [ ] Ningún Composable llama a Retrofit ni al Repository.
- [ ] Todos los ViewModels exponen `StateFlow` (no `MutableStateFlow`).
- [ ] El id del personaje se extrae de la URL, no de la posición.
- [ ] "Cargar más" no duplica personajes y desaparece en la última página.
- [ ] La búsqueda `xyz` muestra el estado vacío.
- [ ] El detalle muestra el nombre del planeta y los títulos de las películas (no URLs).
- [ ] `"unknown"` se muestra como "Desconocido" en la UI.
- [ ] Las películas aparecen ordenadas por episodio.
- [ ] Modo avión → Error → reactivar → Reintentar → Success, sin crash.
- [ ] Eliminé el botón temporal a `detalle/17` y la función secuencial de E6.
- [ ] `INVESTIGACION.md`, `ANALISIS.md` y `README.md` completos, con capturas.

---

## 11. Errores comunes y soluciones

| Síntoma | Causa probable | Solución |
|---|---|---|
| `UnknownHostException` con internet activo | Falta el permiso `INTERNET` o el emulador perdió DNS | Revisa el manifest; reinicia el emulador (Cold Boot) |
| `IllegalArgumentException: baseUrl must end in /` | `BASE_URL` sin `/` final | Usa `https://swapi.dev/api/` |
| `JsonSyntaxException` / `Expected BEGIN_OBJECT but was BEGIN_ARRAY` | El DTO no coincide con el JSON (p. ej., declaraste `films: String`) | Compara campo por campo con la respuesta real del navegador |
| `NumberFormatException` en el mapper | Usaste `toInt()`/`toDouble()` con `"unknown"` o `"1,358"` | Usa `replace(",", "")` + `toDoubleOrNull()` / `toIntOrNull()` |
| Al tocar un personaje se abre otro distinto o un 404 | Usaste la posición en la lista como id | Extrae el id con `url.idDesdeUrl()` |
| "Cargar más" repite los mismos 10 personajes | No incrementaste `paginaActual` o reemplazaste la lista en vez de concatenar | `paginaActual++` y `personajesActuales + nuevos` |
| Doble carga al pulsar "Cargar más" rápido | No se valida `cargandoMas` | Ignora la llamada si ya hay una carga en curso |
| La app crashea sin internet | Una excepción escapa del Repository | Toda llamada al `api` debe ir dentro de `safeCall { }` |
| Se muestra "Error" al salir rápido de una pantalla | Capturaste `CancellationException` como error | Relánzala en el `catch` (ya incluido en `safeCall`) |
| `Cannot create an instance of class ...ViewModel` | El ViewModel recibe parámetros y no pasaste la `Factory` | `viewModel(factory = XViewModel.Factory)` |
| `ClassCastException: Application cannot be cast to HolocronApp` | No registraste `android:name=".HolocronApp"` | Agrégalo en `<application>` del manifest |
| SWAPI tarda mucho o no responde | Caída temporal del servicio | Usa el espejo `https://swapi.py4e.com/api/` (sección 3.4) |

---

## 12. Preguntas de sustentación

En la sustentación se te pedirá **mostrar en tu código** (archivo y línea) la respuesta a preguntas como estas. Prepáralas:

1. Muéstrame el camino completo de un toque en "Cargar más": desde el `onClick` hasta la petición HTTP y de regreso a la pantalla. Nombra cada clase por la que pasa.
2. ¿Dónde se convierte `"unknown"` en "Desconocido"? ¿Por qué en dos lugares distintos (mapper → `null`, UI → texto) y no en uno solo?
3. Si mañana el profesor te pide cambiar SWAPI por el espejo, ¿cuántas líneas cambias y en qué archivo?
4. Explícame qué pasa con las 5 peticiones en paralelo del detalle si el usuario pulsa "Volver" mientras cargan.
5. ¿Qué pasaría si una de las 4 películas responde con error? ¿Se muestra el detalle parcial o un error? ¿Por qué se comporta así `coroutineScope`?
6. ¿Por qué el `DetalleViewModel` no vuelve a pedir los datos al rotar el teléfono?
7. ¿Qué tema de tu investigación cambió la forma en que escribiste tu código? Muéstrame dónde.

---

## 13. Relación con el proyecto final

El Holocrón cubre varios requisitos de "Star Wars Universe Explorer" (`Validacion_StarWars_Guia.pdf`): consumo de más de 2 endpoints, búsqueda de personajes, navegación con parámetros y manejo de estados. Puedes **evolucionar este mismo proyecto** hacia tu entrega final agregando las secciones restantes (planetas, naves, vehículos) sobre la misma arquitectura.
