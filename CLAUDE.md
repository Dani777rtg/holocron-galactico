# Holocrón Galáctico — reglas del proyecto

Taller final de Programación para Dispositivos Móviles (Universidad de Caldas).
App Android en **Kotlin + Jetpack Compose + MVVM** que consume **SWAPI** (`https://swapi.dev/api/`).
Autor: Daniel Fajardo. El enunciado completo está en `docs/enunciado.md` (si existe): ante cualquier duda, manda el enunciado.

## Alcance
- Solo hasta APIs y Coroutines. **Prohibido Room o cualquier persistencia local.** Los datos viven en el ViewModel.
- 4 pantallas: Home, Lista de personajes (búsqueda + "Cargar más"), Detalle de personaje, Lista de películas.
- Toda pantalla con red muestra `Loading`, `Success` y `Error` (con "Reintentar"); la lista de personajes también `Empty`.

## Estructura de paquetes (obligatoria, no inventar otra)
```
com.<autor>.holocron/
 ├── MainActivity.kt, HolocronApp.kt
 ├── di/AppContainer.kt
 ├── data/remote/{RetrofitClient, StarWarsApiService}.kt, data/remote/dto/{PageDto, PersonajeDto, PlanetaDto, PeliculaDto}.kt
 ├── data/mapper/StarWarsMappers.kt
 ├── data/model/{Personaje, DetallePersonaje, Pelicula}.kt
 ├── data/repository/StarWarsRepository.kt
 └── ui/{navigation, home, personajes, detalle, peliculas, components}/
```

## Dependencias (versiones exactas del taller; misma versión en todas las androidx.lifecycle)
```
retrofit 2.11.0 · converter-gson 2.11.0 · kotlinx-coroutines-android 1.7.3
lifecycle-viewmodel-ktx / -viewmodel-compose / -runtime-compose 2.7.0 · navigation-compose 2.7.7
```

## Reglas de código (cada una cuesta puntos si se rompe)
1. **Nunca `!!`.** Usa `?.`, `?:`, `toIntOrNull()`, `toDoubleOrNull()`.
2. **`MutableStateFlow` siempre `private`**; se expone `StateFlow` con `asStateFlow()`.
3. **Ningún archivo de `data/` importa nada de `ui/`.** Las dependencias van UI → Datos.
4. **Los Composables no llaman a Retrofit ni al Repository, no hacen `try/catch` de red, no ordenan ni filtran datos y no lanzan coroutines de red.** Solo dibujan estado y envían eventos.
5. **El id siempre sale de la URL** (`url.idDesdeUrl()`), nunca de la posición en la lista (`people/17/` da 404).
6. DTOs = reflejo exacto del JSON (números como `String`, `@SerializedName` donde haga falta). La limpieza (`"unknown"` → `null`, `"1,358"` → `1358.0`) va en el **mapper**; el texto "Desconocido" va en la **UI**.
7. El Repository es la única puerta a los datos: funciones `suspend` que devuelven `Result<T>` vía `safeCall`, y **siempre relanza `CancellationException`**.
8. Películas ordenadas por `episode_id` en el **Repository**.
9. Detalle: planeta y películas en paralelo con `async`/`awaitAll` dentro de `coroutineScope`.
10. ViewModels sin `Context`, con su `Factory` (`viewModelFactory { initializer { ... } }`) usando `HolocronApp.container`.
11. Navegación pasando **solo el id** (`detalle/{id}`, `NavType.IntType`). "Volver" en todas las pantallas menos Home.
12. `BASE_URL` termina en `/`. Para cambiar al espejo `swapi.py4e.com` se toca **una sola línea**.

## Flujo de trabajo por etapa
Etapas: 0 Preparación · 1 Investigación · 2 Contrato API · 3 Capa de datos · 4 ViewModels · 5 UI y navegación · 6 Robustez · 7 Cierre.

Para cada etapa:
1. **Planear** en plan mode (o `/ecc:plan`) y esperar a que Daniel apruebe el plan.
2. **Construir** en pasos pequeños; compilar seguido (`./gradlew assembleDebug`).
3. **Revisar** con el agente `kotlin-reviewer`; errores de Gradle → `kotlin-build-resolver`.
4. **Verificar** el checkpoint del enunciado y correr `bash scripts/check-rubrica.sh`.
5. **Capturar** la evidencia (ver abajo) y enlazarla en el `.md` que corresponda.
6. **Explicar** a Daniel cada archivo nuevo en 3–5 líneas (él debe sustentarlo).
7. **Commit** con mensaje `Parte N: <descripción>` solo si compila, cumple el checkpoint y pasa el check.

## Capturas de pantalla (obligatorio en todo el proceso)
- Al cumplir cada checkpoint, toma la captura **antes** del commit:
  - Pantalla del emulador: `powershell -ExecutionPolicy Bypass -File scripts/captura.ps1 -Nombre E5_03_busqueda_sky`
  - Escritorio (navegador, Logcat, Gradle, Preview): `powershell -ExecutionPolicy Bypass -File scripts/captura.ps1 -Nombre E2_05_people17_404 -Modo pantalla`
- Nombre: `E{etapa}_{nn}_{descripcion}` en minúsculas y sin tildes. Se guardan en `screenshots/`.
- Después de capturar, enlaza la imagen en `README.md`, `ANALISIS.md` o `INVESTIGACION.md` con ruta relativa.
- Si una captura falla (emulador apagado, adb no responde), anótala en `screenshots/PENDIENTES.md` y sigue.

## Lo que Claude NO hace
- No escribe `INVESTIGACION.md` por Daniel: explica, da fuentes oficiales y revisa límites de palabras y fuentes; Daniel redacta con sus palabras.
- No inventa resultados de la Parte 2 ni de la Parte 6: los datos deben ser observados y medidos.
- No deja en la entrega el botón temporal a `detalle/17` ni `obtenerDetalleSecuencial` (el check con `--entrega` los busca).
