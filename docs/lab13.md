# Laboratory Work 13

Variant 2 uses Redis for book reads, an asynchronous recommendation refresh, and a token purge with a 60-second fixed delay. The benchmark compares five ways of serving the same 250 ms wait.

- [Report (PDF)](lab13-report/Laboratory_Work_13_Report_EN.pdf)
- [Report (Word)](lab13-report/Laboratory_Work_13_Report_EN.docx)
- [Measured results and interpretation](lab13-evidence.md)
- [Raw oha output](lab13-benchmark.json)

## Build and run

From the repository root, use Java 21 or later and Docker. The commands use the existing Maven Wrapper.

```sh
bash ./mvnw clean verify
bash ./mvnw -f testing-spring-lab/pom.xml clean verify
bash ./mvnw -f reactive-demo/pom.xml clean verify
```

The second command runs Lab 12, including its PostgreSQL Testcontainers test. The first and third commands produce runnable JARs.

Start a fresh Redis container and the catalogue in separate terminals. The example ports are suitable for Codex Cloud, where 8080 and 8081 are reserved.

```sh
docker run --rm --name spring-lab13-redis -p 127.0.0.1:6379:6379 redis:7-alpine
```

```sh
java -XX:ActiveProcessorCount=4 -jar target/spring-lab-01-0.0.1-SNAPSHOT.jar \
  --spring.profiles.active=lab13 --server.address=127.0.0.1 --server.port=3013
```

The lab profile seeds an in-memory H2 catalogue with one book and one expired and one unexpired demo token. Start with empty Redis data for each cache demonstration because the H2 catalogue is recreated on startup.

## Check Redis, async refresh, and scheduling

Run the two GET requests in order while watching the Hibernate SQL log. Then edit the title, inspect the evicted key, and fetch the book again.

```sh
base=http://127.0.0.1:3013
curl -fsS "$base/api/books/1"
curl -fsS "$base/api/books/1"
curl -fsS "$base/actuator/caches/books"
docker exec spring-lab13-redis redis-cli --scan --pattern 'books::*'
docker exec spring-lab13-redis redis-cli TTL 'books::1'

curl -fsS -X PUT -H 'Content-Type: application/json' \
  -d '{"title":"Spring in Action, variant 2"}' "$base/api/books/1"
docker exec spring-lab13-redis redis-cli TTL 'books::1'
curl -fsS "$base/api/books/1"
```

The first read and the read after the update each issue one book SELECT. The second identical read is a cache hit. TTL is initially close to 600 seconds and is `-2` after eviction. The DELETE endpoint also evicts its entry.

```sh
for mode in /sync '' /self; do
  curl -fsS -X POST -w '\nHTTP %{http_code} in %{time_total}s\n' \
    "$base/api/recommendations/1/refresh$mode"
done
```

The asynchronous path returns HTTP 202 and works on an `async-` thread. The synchronous baseline and self-invocation path both hold their HTTP request threads for the two-second simulated refresh. Watch the `sched-` logs for the token purge. It starts after 10 seconds, then waits 60 seconds after finishing each run.

## Reproduce the five load tests

Install [oha](https://github.com/hatoo/oha/releases/tag/v1.17.0) 1.17.0. Use four JVM processors for a repeatable demonstration and run one measurement at a time on loopback. Stop the catalogue profile before benchmarking, so its cache and scheduled work are out of the request path.

Start MVC with platform threads. The `perf` profile caps the Tomcat pool at 20, binds to loopback, and enables the temporary `/api/slow` endpoint.

```sh
java -XX:ActiveProcessorCount=4 -jar target/spring-lab-01-0.0.1-SNAPSHOT.jar \
  --spring.profiles.active=perf --server.port=3014 \
  --spring.threads.virtual.enabled=false
```

From a second terminal, sample the thread and run the warm-up and measured run.

```sh
bench() {
  curl -fsS "$1"
  oha -n 500 -c 50 --output-format json "$1" >/dev/null
  oha -n 2000 -c 200 --output-format json "$1"
}
bench http://127.0.0.1:3014/api/slow
```

Stop MVC, set `--spring.threads.virtual.enabled=true`, restart the same JAR, and repeat the same `bench` command. Stop MVC after the second run. Start the separate reactive application with four Netty event-loop workers.

```sh
java -XX:ActiveProcessorCount=4 -Dreactor.netty.ioWorkerCount=4 \
  -jar reactive-demo/target/reactive-demo-0.0.1-SNAPSHOT.jar --server.port=3015
```

```sh
bench http://127.0.0.1:3015/slow
bench http://127.0.0.1:3015/blocking
bench http://127.0.0.1:3015/blocking-offloaded
```

The offloaded path retains the sleep so it can be compared directly with the deliberately blocking path. The benchmark endpoints bind to loopback, and the catalogue has no `/api/slow` route unless `perf` is active.
