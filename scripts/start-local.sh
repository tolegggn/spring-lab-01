#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [ -f /workspace/.setup/spring-lab-01/env.sh ]; then
  source /workspace/.setup/spring-lab-01/env.sh
fi
if docker container inspect springlab-lab10-db >/dev/null 2>&1; then
  docker start springlab-lab10-db >/dev/null
else
  docker run --name springlab-lab10-db \
    -e POSTGRES_DB=springlab -e POSTGRES_USER=springlab -e POSTGRES_PASSWORD=springlab \
    -p 127.0.0.1:5432:5432 -d postgres:16
fi
for attempt in {1..60}; do
  if docker exec springlab-lab10-db pg_isready -U springlab -d springlab >/dev/null 2>&1; then
    break
  fi
  if [ "$attempt" -eq 60 ]; then echo 'PostgreSQL did not become ready.' >&2; exit 1; fi
  sleep 1
done
maven_settings=()
if [ -f /workspace/.setup/spring-lab-01/maven-settings.xml ]; then
  maven_settings=(-s /workspace/.setup/spring-lab-01/maven-settings.xml)
fi
sh mvnw -B -ntp "${maven_settings[@]}" -DskipTests package
exec java -jar target/spring-lab-01-0.0.1-SNAPSHOT.jar
