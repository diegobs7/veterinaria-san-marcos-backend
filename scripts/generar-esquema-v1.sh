#!/usr/bin/env bash
# Genera db/migration/V1__esquema_inicial.sql a partir de una base LIMPIA creada por Hibernate.
# Uso (desde la raíz del repo, con el .env cargado):
#   set -a; source .env; set +a
#   ./scripts/generar-esquema-v1.sh veterinaria_v1
# Si el MySQL corre en el contenedor "vet-mysql" (docker-compose), usa el mysqldump del contenedor
# con el usuario root (DB_ROOT_PASSWORD). No usar una base antigua: arrastraría columnas que ya no existen.
set -euo pipefail

BASE="${1:?Indica el nombre de la base limpia, por ejemplo veterinaria_v1}"
CONTENEDOR="${CONTENEDOR_MYSQL:-vet-mysql}"
SALIDA="src/main/resources/db/migration/V1__esquema_inicial.sql"
OPCIONES=(--no-data --no-tablespaces --skip-comments --skip-triggers --skip-add-drop-table --skip-set-charset)

volcar() {
  if docker ps --format '{{.Names}}' 2>/dev/null | grep -qx "$CONTENEDOR"; then
    : "${DB_ROOT_PASSWORD:?Falta DB_ROOT_PASSWORD (carga el .env)}"
    docker exec -e MYSQL_PWD="$DB_ROOT_PASSWORD" "$CONTENEDOR" mysqldump -uroot "${OPCIONES[@]}" "$BASE"
  else
    : "${DB_USER:?Falta DB_USER (carga el .env)}"
    mysqldump -h "${DB_HOST:-localhost}" -P "${DB_PORT:-3306}" -u "$DB_USER" -p "${OPCIONES[@]}" "$BASE"
  fi
}

mkdir -p "$(dirname "$SALIDA")"

{
  echo "-- Esquema inicial de la veterinaria (generado desde una base limpia)"
  echo "SET FOREIGN_KEY_CHECKS = 0;"
  echo
  volcar | sed -E 's/ AUTO_INCREMENT=[0-9]+//; /^\/\*![0-9]+ .*\*\/;$/d' | cat -s
  echo
  echo "SET FOREIGN_KEY_CHECKS = 1;"
} > "$SALIDA"

echo "Listo: $SALIDA"
grep -c "CREATE TABLE" "$SALIDA" | xargs echo "Tablas creadas:"
