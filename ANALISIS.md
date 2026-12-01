# ANALISIS — Experimentos y pruebas de robustez (Parte 6)

Pruebas hechas el 30/11/2026 en el emulador `ourtalent36` (Android 16, API 36) contra `https://swapi.dev/api/`.
Para cada escenario: **(a)** qué se esperaba, **(b)** qué pasó (con captura) y **(c)** si hubo bug y cómo se corrigió.

| # | Escenario | Estado |
|---|---|---|
| E1 | Sin internet desde el inicio | ✅ |
| E2 | Se cae la red al paginar | ✅ |
| E3 | Búsqueda sin resultados | ✅ |
| E4 | Recurso inexistente (`detalle/17`) | ✅ |
| E5 | Rotación durante la carga / en el detalle | ✅ |
| E6 | Secuencial vs. paralelo | ✅ |

---

## E1 — Sin internet desde el inicio

- **(a) Esperado:** con modo avión activado antes de entrar a Personajes, aparece `ErrorView` con "Sin conexión. Revisa tu internet e inténtalo de nuevo." Al reactivar la red y pulsar "Reintentar", la lista carga.
- **(b) Resultado:** se automatizó con la prueba instrumentada `c_E1_sinInternetDesdeElInicio_reintentarCarga` (`app/src/androidTest/.../RobustezInstrumentedTest.kt`). La prueba activa el modo avión del emulador con `cmd connectivity airplane-mode enable`, toca "Personajes", comprueba el mensaje, desactiva el modo avión, toca "Reintentar" y espera a que aparezca "Luke Skywalker". Se ejecutó dos veces y pasó las dos.

  ![E1 sin conexión](screenshots/E6_01a_E1_sin_conexion.jpg)
  ![E1 tras Reintentar](screenshots/E6_01b_E1_reintentar_lista_carga.jpg)
- **(c) Bug / corrección:** ninguno. Sin internet, Retrofit lanza una `IOException`; el Repository la devuelve como `Result.failure` y el ViewModel la traduce a `Error(mensaje)`, sin crash.

## E2 — Se cae la red al paginar

- **(a) Esperado:** con la lista ya cargada, se desactiva la red y se pulsa "Cargar más". La lista ya cargada **se conserva** y debajo aparece el mensaje de `errorPaginacion` con "Reintentar" (no pasa a error de pantalla completa).
- **(b) Resultado:** se automatizó con `b_E2_seCaeLaRedAlPaginar_conservaLaLista`: carga la página 1, activa el modo avión, baja hasta "Cargar más" y lo toca. Los 10 personajes siguen en pantalla (de Luke a Obi-Wan Kenobi) y al final aparece "Sin conexión. Revisa tu internet e inténtalo de nuevo." con el botón "Reintentar". Pasó en las dos ejecuciones.

  ![E2](screenshots/E6_02_E2_lista_conservada_error_paginacion.jpg)
- **(c) Bug / corrección:** ninguno. `cargarMas()` copia el `Success` actual y solo llena `errorPaginacion`. Además, la prueba unitaria `cargarMas_conError_conservaLaListaYMuestraErrorDePaginacion` del bonus verifica la misma regla sin emulador.

### Cómo se hicieron E1 y E2 (pruebas instrumentadas)

`RobustezInstrumentedTest` usa Compose UI Test (`createAndroidComposeRule<MainActivity>()`) contra SWAPI real:
- `a_cargarMas_agregaLaSiguientePagina`: "Cargar más" agrega la página 2 sin duplicar (checkpoint 5.3).
- `b_E2_...` y `c_E1_...`, descritas arriba.
- El modo avión se activa desde la prueba con el comando del sistema y **siempre se restaura** en `@After`.
- Las pausas de 12 s (`pausaParaCaptura`) existen solo para tomar las capturas de evidencia mientras la prueba corre.

**Resultado: 3 de 3 pruebas pasaron en dos ejecuciones** (2 min 4 s cada una).

![Pruebas instrumentadas](screenshots/E6_07_pruebas_instrumentadas_3_de_3.jpg)

## E3 — Búsqueda sin resultados

- **(a) Esperado:** buscar `xyz` muestra `EmptyView` con la consulta, sin crash ni pantalla en blanco.
- **(b) Resultado:** se muestra "Ningún registro del Holocrón coincide con «xyz»". SWAPI respondió `{"count":0,...,"results":[]}` y el ViewModel emitió `Empty("xyz")`.

  ![E3](screenshots/E5_05_busqueda_xyz_vacio.jpg)
- **(c) Bug / corrección:** ninguno.
- **Hallazgo:** el teclado flotante de Gboard tapaba parte del mensaje en la primera captura; se cambió a barra horizontal solo para la foto. No es un problema de la app.

## E4 — Recurso inexistente

- **(a) Esperado:** al navegar a `detalle/17` (id que no existe), mensaje de "no encontrado" sin crash.
- **(b) Resultado:** se agregó **temporalmente** un botón en Home que navega a `detalle/17`. La pantalla muestra "No encontramos ese registro en el Holocrón." con el botón "Reintentar". En Logcat el Repository registró `Fallo de red: HttpException` / `retrofit2.HttpException: HTTP 404`, capturado por `safeCall` y convertido en `Result.failure`.

  ![E4 pantalla](screenshots/E6_04a_detalle17_no_encontrado.jpg)
  ![E4 Logcat](screenshots/E6_04b_logcat_http404.jpg)
- **(c) Bug / corrección:** ninguno. **El botón temporal se retiró** (verificado con `bash scripts/check-rubrica.sh --entrega`).

## E5 — Rotación en el detalle

- **(a) Esperado:** al rotar el teléfono en el detalle no se pierde el estado y en Logcat **no** se duplica la línea `Detalle {id} en ... ms`.
- **(b) Resultado:** se abrió el detalle de Luke (`Detalle 1 en 161 ms` a las 18:54:39) y se rotó a horizontal a las 18:54:59. El detalle siguió en pantalla y **no apareció una segunda línea** `Detalle 1 en ...`: `DetalleViewModel.cargar(id)` ignora el id que ya tiene cargado aunque el `LaunchedEffect` se vuelva a ejecutar.

  ![E5 rotación](screenshots/E6_05a_rotacion_detalle_conservado.jpg)
  ![E5 Logcat](screenshots/E6_05b_logcat_sin_peticion_duplicada.jpg)
- **(c) Bug / corrección:** ninguno.
- **Nota:** la rotación se hizo con el detalle ya cargado. SWAPI respondió en ~160 ms, así que no dio tiempo de rotar mientras se veía el spinner; la protección del ViewModel es la misma en ambos casos porque compara el id antes de pedir.

## E6 — Secuencial vs. paralelo (detalle de Luke Skywalker, id 1)

Se creó **temporalmente** `obtenerDetalleSecuencial(id)` en el Repository (planeta y luego cada película en un `for`, sin `async`) y un interruptor temporal en `DetalleViewModel`. Se abrió el detalle de Luke 3 veces con cada versión. Luke requiere 6 peticiones: 1 del personaje, 1 del planeta y 4 de películas.

| Intento | Secuencial (ms) | Paralelo (ms) |
|---|---:|---:|
| 1 | 783 | 341 |
| 2 | 776 | 215 |
| 3 | 753 | 329 |
| **Promedio** | **770,7** | **295,0** |

![E6 secuencial](screenshots/E6_06a_logcat_secuencial.jpg)
![E6 paralelo](screenshots/E6_06b_logcat_paralelo.jpg)

**Análisis:** la versión paralela fue en promedio **~2,6 veces más rápida**.
- En secuencia el tiempo total es aproximadamente la **suma** de las 6 peticiones: 770 ms / 6 ≈ 128 ms por petición.
- En paralelo, después de pedir el personaje, las 5 peticiones restantes (planeta + 4 películas) salen al mismo tiempo dentro de `coroutineScope`, y el total es aproximadamente **personaje + la más lenta de las 5** (≈ 2 peticiones).
- **Comparación con la estimación del Tema 5** (300 ms por petición → ~1800 ms en secuencia y ~600 ms en paralelo): la proporción se cumple (≈ 6 peticiones contra ≈ 2), pero los valores absolutos fueron menores porque SWAPI respondió más rápido que 300 ms. Los tiempos varían entre intentos por la latencia de la red, la caché de conexiones HTTP (las conexiones reutilizadas son más rápidas) y la carga del servidor.

**(c)** La función secuencial y el interruptor **se eliminaron** antes del commit (verificado con `check-rubrica.sh --entrega`: "Sin código temporal").

---

## Bonus (Parte 7) — Opción C: pruebas unitarias del ViewModel

**Qué se hizo**
- Se creó la interfaz `data/repository/StarWarsDataSource.kt` con las 4 funciones públicas del Repository. `StarWarsRepository` la implementa (`override`), y los tres ViewModels y el `AppContainer` dependen de la **interfaz**, no de la clase concreta (inyección de dependencias manual).
- En `app/src/test/.../ui/personajes/PersonajesViewModelTest.kt` hay un `FakeRepository` que devuelve datos controlados, sin red.
- Se agregó `kotlinx-coroutines-test` (`testImplementation`). En `@Before` se usa `Dispatchers.setMain(UnconfinedTestDispatcher())`, porque `viewModelScope` usa `Dispatchers.Main`, que no existe en la JVM, y en `@After` se usa `Dispatchers.resetMain()`.

**Pruebas (6) y qué verifican**

| Prueba | Estado esperado |
|---|---|
| `cargaInicial_exitosa_emiteSuccess` | `Success` con la página 1 |
| `busquedaSinResultados_emiteEmptyConLaConsulta` | `Empty("xyz")` (el texto llega recortado con `trim()`) |
| `sinInternet_emiteErrorConMensajeAmable` | `Error("Sin conexión. …")` ante una `IOException` |
| `cargarMas_concatenaSinDuplicados` | La página 2 se concatena y no se repiten ids |
| `cargarMas_conError_conservaLaListaYMuestraErrorDePaginacion` | La lista se conserva y aparece `errorPaginacion` (la lógica de E2) |
| `reintentar_despuesDeError_cargaLaLista` | `Error` → `reintentar()` → `Success` |

**Resultado:** `./gradlew testDebugUnitTest` → **16 pruebas, 0 fallos** (6 del ViewModel + 9 de mappers + 1 de ejemplo).

![Pruebas](screenshots/E7_01_pruebas_viewmodel_y_mappers.png)

**Por qué sirve:** la prueba `cargarMas_conError_...` comprueba en segundos, sin emulador ni modo avión, la regla más delicada de la paginación: un fallo al cargar más no borra lo que el usuario ya tenía. La prueba instrumentada E2 lo confirma además en el emulador con la red realmente caída.
