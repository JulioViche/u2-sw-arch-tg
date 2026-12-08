#!/bin/sh
set -eu
cd "$(dirname "$0")"

container=nube_java_restful-mysql-1
volume=java_restful_nube_data

: "${MYSQL_ROOT_PASSWORD:?Iniciar con iniciar.ps1 para cargar credenciales locales seguras}"
: "${MYSQL_USER:?Iniciar con iniciar.ps1 para cargar credenciales locales seguras}"
: "${MYSQL_PASSWORD:?Iniciar con iniciar.ps1 para cargar credenciales locales seguras}"

if docker container inspect "$container" >/dev/null 2>&1; then
  attached=$(docker inspect --format '{{range .Mounts}}{{.Name}} {{end}}' "$container")
  case " $attached " in
    *" $volume "*) ;;
    *) echo "El contenedor $container no usa el volumen esperado; se cancela." >&2; exit 1 ;;
  esac
  docker rm -f "$container" >/dev/null
fi

if docker volume inspect "$volume" >/dev/null 2>&1; then
  docker volume rm "$volume" >/dev/null
fi

docker compose -p nube_java_restful -f docker-compose.local.yml up -d --wait
ready=false
for attempt in $(seq 1 60); do
  if docker exec "$container" mysqladmin ping --silent -h 127.0.0.1 -uroot >/dev/null 2>&1; then
    ready=true
    break
  fi
  sleep 1
done
[ "$ready" = true ] || { echo 'MySQL no abrió el puerto TCP tras inicializarse.' >&2; exit 1; }
MYSQL_PWD=$MYSQL_ROOT_PASSWORD
export MYSQL_PWD
for sql in 01_schema.sql 02_seed.sql 03_cuentas_prueba.sql; do
  docker exec -e MYSQL_PWD "$container" sh -c "mysql -uroot < /seed/$sql"
done
unset MYSQL_PWD
echo 'Volumen java_restful_nube_data recreado y scripts SQL aplicados.'
