# Holocrón Galáctico

App Android en **Kotlin + Jetpack Compose + MVVM** que consume **SWAPI** (`https://swapi.dev/api/`).
Taller final de Programación para Dispositivos Móviles — Universidad de Caldas.
Autor: Daniel Fajardo.

**API usada:** swapi.dev

## Progreso

| Etapa | Estado |
|---|---|
| 0 · Preparación (proyecto, dependencias, paquetes) | ✅ |
| 1 · Investigación (`INVESTIGACION.md`) | ⏳ |
| 2 · Contrato de la API | ✅ |
| 3 · Capa de datos | ✅ |
| 4 · ViewModels | ✅ |
| 5 · UI y navegación | ⏳ |
| 6 · Robustez (`ANALISIS.md`) | ⏳ |

## Evidencia — Etapa 0

**Gradle sincronizado con las dependencias del taller**
![Gradle sync](screenshots/E0_01_gradle_sync_ok.jpg)

**Estructura de paquetes (sección 4.5)**
![Estructura de paquetes](screenshots/E0_02_estructura_paquetes.jpg)

**App ejecutándose en el emulador**
![App corriendo](screenshots/E0_03_app_corriendo.jpg)

## Evidencia — Etapa 3 (capa de datos)

**Pruebas de los mappers (checkpoint 3.4): 9 de 9 pasan**
![Pruebas mappers](screenshots/E3_01_pruebas_mappers.png)

**La app compila y arranca con `HolocronApp` registrada (checkpoint 3.6)**
![App arranca](screenshots/E3_02_app_arranca_holocronapp.jpg)

## Evidencia — Etapa 4 (ViewModels)

**Los 3 ViewModels compilan, cada uno con su `Factory` y exponiendo solo `StateFlow` (checkpoint 4.4)**
![Build ViewModels](screenshots/E4_01_build_viewmodels_ok.jpg)

## Contrato de la API

Datos **observados** el 26/11/2026 contra `https://swapi.dev/api/` (navegador + verificación con `curl`).

### 1. Campos de `people` que usa la app

| Campo JSON | Tipo en el JSON (ejemplos reales) | Tipo en el dominio | Nota |
|---|---|---|---|
| `name` | String (`"Luke Skywalker"`) | `String` | — |
| `height` | String (`"172"`, `"unknown"`) | `Int?` | `"unknown"` → `null` |
| `mass` | String (`"77"`, `"unknown"` en Tarkin, `"1,358"` en Jabba) | `Double?` | quitar la coma; `"unknown"` → `null` |
| `birth_year` | String (`"19BBY"`, `"unknown"`) | `String` | se muestra tal cual |
| `gender` | String (`"male"`, `"female"`, `"n/a"`, `"hermaphrodite"`) | `String` | — |
| `homeworld` | String URL (`".../planets/1/"`) | `String` (nombre del planeta) | se pide `planets/{id}/` |
| `films` | Array de String URL (`[".../films/1/", ...]`) | `List<String>` (títulos) | se pide cada `films/{id}/` |
| `url` | String URL (`".../people/1/"`) | `Int` (`id`) | el JSON **no trae** `id`: se extrae de la URL |

### 2. Paginación: `people/?page=9`
- `count = 82`, `"next": null` y `"previous": ".../people/?page=8"`.
- **Conclusión:** `next == null` significa que es la última página → `hayMas = false` y se oculta "Cargar más". Pedir una página que no existe (`?page=99`) responde **404**, por eso nunca se calcula la página "a mano".

### 3. `people/17/`
- Responde **HTTP 404** con `{"detail":"Not found."}`.
- En `people/?page=2` los ids observados son `11, 12, 13, 14, 15, 16, 18, 19, 20, 21`: **falta el 17**.
- **Conclusión:** los ids no son consecutivos. El id de cada personaje se extrae de su `url`, nunca de la posición en la lista.

### 4. Orden de `films/`
- Llegan 6 películas en este orden de `episode_id`: **4, 5, 6, 1, 2, 3** (A New Hope primero).
- **La app las muestra ordenadas por episodio 1 → 6**; el orden lo aplica el `Repository`, no el Composable.

### Búsqueda
- `people/?search=sky` → `count: 3` (Luke Skywalker, Anakin Skywalker, Shmi Skywalker).
- `people/?search=xyz` → `{"count":0,"next":null,"previous":null,"results":[]}` → estado **Empty**.

### Evidencia

| Captura | Qué muestra |
|---|---|
| ![](screenshots/E2_01_people_lista.jpg) | `people/`: `count 82`, `next` a la página 2 |
| ![](screenshots/E2_02_people_page9_next_null.jpg) | `people/?page=9`: `next: null` |
| ![](screenshots/E2_03_search_sky.jpg) | `?search=sky`: 3 resultados |
| ![](screenshots/E2_04_search_xyz_vacio.jpg) | `?search=xyz`: lista vacía |
| ![](screenshots/E2_05_people_1.jpg) | `people/1/`: Luke, sin campo `id` |
| ![](screenshots/E2_06_people17_404.jpg) | `people/17/`: Not found (404) |
| ![](screenshots/E2_07_films_orden.jpg) | `films/`: la primera es el episodio 4 |
