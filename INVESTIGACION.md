# INVESTIGACIÓN — Holocrón Galáctico (Parte 1)

Daniel Fajardo · Programación para Dispositivos Móviles · Universidad de Caldas

---

## Tema 1 — Arquitectura recomendada por Google

**1. Capas.** Google recomienda separar la app en capas. La **capa de UI** muestra la información y recibe lo que el usuario toca; en mi app son los Composables y los ViewModels. La **capa de datos** consigue la información y la deja lista; en mi app es el `StarWarsRepository` con Retrofit. Hay una **capa de dominio** opcional para lógica que se repite en muchas partes. Yo no la usé porque mi app es pequeña y el Repository alcanza. La regla es que la UI depende de los datos, nunca al revés.

**2. Fuente única de verdad.** Cada dato tiene un solo dueño, y solo ese dueño lo puede cambiar. Los demás solo lo leen. Así no hay dos versiones distintas del mismo dato. En mi app, la información de SWAPI solo entra por el Repository, y el estado de cada pantalla lo cambia únicamente su ViewModel.

**3. Mis clases en las capas:**

```
UI:     HomeScreen · PersonajesScreen · DetalleScreen · PeliculasScreen
          ↓ eventos        ↑ estado (StateFlow)
        PersonajesViewModel · DetalleViewModel · PeliculasViewModel
          ↓ suspend fun / Result<T>
DATOS:  StarWarsRepository (+ mappers)
          ↓
        StarWarsApiService (Retrofit) → https://swapi.dev/api/
```

Para comprobarlo, mi script `check-rubrica.sh` revisa que ningún archivo de `data/` importe algo de `ui/`.

**Fuentes:** https://developer.android.com/topic/architecture

---

## Tema 2 — MVVM y flujo de datos unidireccional

**1. Model, View y ViewModel en Compose.** El **Model** es el que trae y guarda los datos: mi `StarWarsRepository` y las clases `Personaje`, `DetallePersonaje` y `Pelicula`. La **View** son los Composables, como `PersonajesScreen`: solo pintan lo que dice el estado y avisan cuando el usuario toca algo. El **ViewModel**, por ejemplo `PersonajesViewModel`, guarda el estado de la pantalla y convierte lo que hace el usuario (buscar, cargar más) en pedidos al Repository.

**2. ¿Por qué `StateFlow` y no `MutableStateFlow`?** En mi ViewModel, `_uiState` es un `MutableStateFlow` privado y hacia afuera solo sale `uiState` de lectura. Si la pantalla pudiera escribir el estado, habría dos dueños: el ViewModel podría tener una lista y la pantalla mostrar otra, y sería muy difícil saber quién cambió qué. El estado baja del ViewModel a la pantalla, y los eventos suben de la pantalla al ViewModel.

**3. ¿Por qué sobrevive a la rotación?** Cuando giro el teléfono, Android destruye y vuelve a crear la pantalla, pero el ViewModel no se destruye. Por eso el estado sigue ahí. Lo comprobé en el experimento E5: giré el teléfono en el detalle de Luke y en Logcat no apareció una segunda petición.

**Fuentes:** https://developer.android.com/topic/architecture/ui-layer

---

## Tema 3 — Patrón Repository, DTO y Mapper

**1. ¿Qué resuelve el Repository?** Es la única puerta para llegar a los datos. Los ViewModels le piden "dame los personajes" y no saben si eso viene de SWAPI, de otra API o de otro lado. Si mañana cambio de API, cambio los DTOs, el ApiService y los mappers, pero los ViewModels quedan igual, porque siguen recibiendo un `Result<List<Personaje>>`. Por ejemplo, pasar al espejo `swapi.py4e.com` es cambiar una sola línea en `RetrofitClient.kt`.

**2. DTO contra modelo de dominio.** El DTO copia el JSON tal como llega. En `PersonajeDto`, `mass` es un `String`, porque SWAPI manda `"77"`, `"unknown"` o `"1,358"`. El modelo de dominio es la versión limpia que usa la app: en `DetallePersonaje`, `masaKg` es un `Double?`, y esos tres casos quedan como `77.0`, `null` y `1358.0`.

**3. ¿Dónde se limpian los datos?** En el mapper, en la capa de datos. La función `aDoubleONull()` quita la coma y convierte `"unknown"` en `null`. Así todas las pantallas reciben el dato ya limpio y lo puedo probar sin abrir la app: mis pruebas de mappers pasan las 9. El Composable no debe limpiar datos porque su trabajo es solo mostrar. Lo único que hace la UI es decidir que un `null` se ve como "Desconocido".

**Fuentes:** https://developer.android.com/topic/architecture/data-layer

---

## Tema 4 — Modelado de estados de UI

**1. ¿Por qué `sealed interface` y no varios `Boolean`?** Con `isLoading`, `hasError` e `isEmpty` se pueden dar combinaciones que no tienen sentido, como estar cargando y con error al mismo tiempo. Con una `sealed interface` la pantalla solo puede estar en un estado a la vez, y el `when` me obliga a dibujar todos los casos: si se me olvida uno, el compilador me avisa.

**2. Estados de mi lista de personajes** (`PersonajesUiState`):
- `Loading`: primera carga o búsqueda en curso.
- `Success` normal: la lista con el botón "Cargar más".
- `Success` con `cargandoMas = true`: la lista y un spinner pequeño al final.
- `Success` con `errorPaginacion`: falló "Cargar más", pero la lista se conserva.
- `Success` con `hayMas = false`: última página o resultado de búsqueda, sin botón.
- `Empty(consulta)`: la búsqueda no encontró nada.
- `Error(mensaje)`: falló la primera carga o la búsqueda.

**3. Estado imposible.** Es una combinación que nunca debería pasar, como "vacío pero con datos" o "cargando y con error". La `sealed interface` lo evita porque cada estado es una clase distinta: la pantalla no puede ser `Empty` y `Error` al mismo tiempo.

**Fuentes:** https://developer.android.com/topic/architecture/ui-layer

---

## Tema 5 — Coroutines: concurrencia estructurada y peticiones en paralelo

**1. Concurrencia estructurada.** Toda coroutine vive dentro de un "jefe" (un scope) que la controla. Si el jefe se cancela, se cancelan todas sus coroutines. `viewModelScope` cancela todo cuando el ViewModel se destruye, por ejemplo al pulsar "Volver". `coroutineScope { }`, que uso en `obtenerDetalle`, espera a que terminen todas las peticiones de adentro, y si una falla, cancela las demás.

**2. `launch` contra `async`.** `launch` es "haz esto" y no devuelve nada; lo uso en los ViewModels para cargar datos. `async` es "tráeme un resultado" y luego lo recojo con `await()`; lo uso para pedir el planeta y las películas al mismo tiempo.

**3. Estimación para Luke.** Son 6 peticiones: el personaje, el planeta y 4 películas. Con 300 ms cada una:
- **En secuencia:** 6 × 300 = ~1800 ms.
- **En paralelo:** primero el personaje (300 ms) y luego las otras 5 al mismo tiempo (~300 ms), en total ~600 ms.

En mi experimento E6 medí 770 ms contra 295 ms. La proporción se cumple, pero SWAPI respondió más rápido de 300 ms.

**4. ¿Por qué relanzar `CancellationException`?** Es la forma en que Kotlin detiene una coroutine. Si la atrapo y no la relanzo, la coroutine no se entera de que la cancelaron, y el usuario podría ver un error falso al salir rápido de una pantalla. Por eso mi `safeCall` la vuelve a lanzar.

**Fuentes:** https://developer.android.com/kotlin/coroutines · https://kotlinlang.org/docs/composing-suspending-functions.html

---

## Tema 6 — Manejo de errores en red

**1. `IOException` contra `HttpException`.** `IOException` (como `UnknownHostException` o `SocketTimeoutException`) significa que la petición no llegó o no hubo respuesta: es lo que pasa **sin internet**. `HttpException` significa que el servidor sí respondió, pero con un código de error. Si pido `people/17/`, SWAPI responde **404** y sale un `HttpException`; lo vi en Logcat en el experimento E4.

**2. Ventaja de `Result<T>`.** El ViewModel no tiene que llenarse de `try/catch`: solo revisa si salió bien o mal con `fold`. Además, ningún error de red llega a la pantalla sin control, así que la app no se cierra cuando no hay internet.

**3. Mensajes para el usuario:**
- **Sin internet:** "Sin conexión. Revisa tu internet e inténtalo de nuevo."
- **No encontrado:** "No encontramos ese registro en el Holocrón."
- **Error del servidor (5xx):** "El Holocrón no responde en este momento. Inténtalo más tarde."

**Fuentes:** https://square.github.io/retrofit/ · https://developer.android.com/topic/architecture/data-layer
