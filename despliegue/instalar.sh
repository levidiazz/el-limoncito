#!/bin/bash
# Instala El Limoncito en macOS o Linux (Sprint 5).
# Uso, desde la carpeta del proyecto:  bash despliegue/instalar.sh
set -e
cd "$(dirname "$0")/.."

echo "1/4 Revisando Java 17 o posterior..."
java -version 2>&1 | head -1 || { echo "Instala Java 17 (https://adoptium.net) y vuelve a ejecutar."; exit 1; }

echo "2/4 Revisando PostgreSQL y sus herramientas de respaldo..."
command -v psql >/dev/null || { echo "Instala PostgreSQL y agrega su carpeta bin al PATH."; exit 1; }
command -v pg_dump >/dev/null || echo "Aviso: pg_dump no está en el PATH; indica su ruta en limoncito.respaldo.pg-dump."
psql -U "${DB_USUARIO:-postgres}" -h localhost -lqt | cut -d '|' -f 1 | grep -qw el_limoncito \
  || createdb -U "${DB_USUARIO:-postgres}" -h localhost el_limoncito
echo "   Base de datos el_limoncito lista."

echo "3/4 Instalando las bibliotecas de Python del módulo de predicción..."
python3 -m venv ia/.venv
ia/.venv/bin/pip install -q -r ia/requirements.txt

echo "4/4 Compilando la plataforma..."
mvn -q -DskipTests package
mkdir -p respaldos logs
echo "Listo. Para iniciar:  bash despliegue/iniciar.sh"
