#!/usr/bin/env bash
# Revisa las penalizaciones de la rúbrica del taller Holocrón.
# Uso:  bash scripts/check-rubrica.sh            (durante el desarrollo)
#       bash scripts/check-rubrica.sh --entrega  (antes de entregar: también busca código temporal)
# Sale con código 1 si encuentra algo que cuesta puntos.

cd "$(dirname "$0")/.." || exit 1
SRC="app/src/main/java"
ENTREGA=false
[ "$1" = "--entrega" ] && ENTREGA=true
FALLOS=0

falla() { echo "  ✗ $1"; FALLOS=$((FALLOS + 1)); }
ok()    { echo "  ✓ $1"; }

if [ ! -d "$SRC" ]; then
  echo "No existe $SRC todavía (¿se creó el proyecto?). Nada que revisar."
  exit 0
fi

echo "== Rúbrica Holocrón =="

# 1. Uso de !! (−2 c/u)
R=$(grep -rn --include=*.kt '!!' "$SRC" | grep -v '^\s*//')
[ -n "$R" ] && { falla "Uso de !! (−2 c/u):"; echo "$R" | sed 's/^/      /'; } || ok "Sin !!"

# 2. MutableStateFlow público (−5 c/u)
R=$(grep -rnE --include=*.kt '(val|var)[[:space:]]+[A-Za-z_]+[[:space:]]*(:|=)[[:space:]]*MutableStateFlow' "$SRC" | grep -v 'private')
[ -n "$R" ] && { falla "MutableStateFlow público (−5 c/u):"; echo "$R" | sed 's/^/      /'; } || ok "MutableStateFlow siempre private"

# 3. data/ importando ui/ (arquitectura rota)
DATA_DIRS=$(find "$SRC" -type d -name data)
R=""
for d in $DATA_DIRS; do
  R+=$(grep -rnE --include=*.kt '^import .*\.ui(\.|$)' "$d")
done
[ -n "$R" ] && { falla "Archivos de data/ que importan ui/:"; echo "$R" | sed 's/^/      /'; } || ok "data/ no depende de ui/"

# 4. Composables con red, repository u ordenamiento (Capa de datos = 0)
R=$(find "$SRC" -name '*Screen.kt' -exec grep -nHE 'Repository|RetrofitClient|ApiService|safeCall|catch[[:space:]]*\(|\.sorted|\.sortedBy|\.sortedWith|\.filter[[:space:]]*\{' {} +)
[ -n "$R" ] && { falla "Composables con lógica de datos (Capa de datos vale 0):"; echo "$R" | sed 's/^/      /'; } || ok "Screens sin red ni ordenamiento"

# 5. Room prohibido
grep -rqs 'androidx.room' app/build.gradle.kts gradle/libs.versions.toml && falla "Se encontró Room (prohibido)" || ok "Sin Room"

# 6. BASE_URL termina en /
R=$(grep -rhE --include=*.kt 'BASE_URL[[:space:]]*=' "$SRC")
if [ -z "$R" ]; then echo "  · BASE_URL aún no definida"
elif echo "$R" | grep -qE '/"'; then ok "BASE_URL termina en /"
else falla "BASE_URL no termina en /: $R"; fi

# 7. Permiso INTERNET
MANIFEST="app/src/main/AndroidManifest.xml"
if [ -f "$MANIFEST" ]; then
  grep -q 'android.permission.INTERNET' "$MANIFEST" && ok "Permiso INTERNET" || falla "Falta el permiso INTERNET en el manifest"
fi

# 8. Código temporal (solo con --entrega)
if $ENTREGA; then
  R=$(grep -rnE --include=*.kt 'obtenerDetalleSecuencial|"detalle/17"' "$SRC")
  [ -n "$R" ] && { falla "Código temporal sin eliminar:"; echo "$R" | sed 's/^/      /'; } || ok "Sin código temporal (E4/E6)"
fi

echo
if [ "$FALLOS" -gt 0 ]; then
  echo "Resultado: $FALLOS problema(s). Corrige antes del commit."
  exit 1
fi
echo "Resultado: todo en orden."
