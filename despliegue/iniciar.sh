#!/bin/bash
# Inicia El Limoncito con el perfil de producción (Sprint 5).
# Uso, desde la carpeta del proyecto:  bash despliegue/iniciar.sh
cd "$(dirname "$0")/.."
JAR=$(ls target/el-limoncito-*.jar 2>/dev/null | grep -v original | head -1)
if [ -z "$JAR" ]; then
  echo "No se encontró el archivo .jar. Ejecuta primero: bash despliegue/instalar.sh"
  exit 1
fi
PYTHON=python3
[ -x ia/.venv/bin/python ] && PYTHON=ia/.venv/bin/python
echo "Iniciando El Limoncito en http://localhost:8080 (Ctrl + C para detener)..."
exec java -jar "$JAR" --spring.profiles.active=produccion --limoncito.ia.python="$PYTHON"
