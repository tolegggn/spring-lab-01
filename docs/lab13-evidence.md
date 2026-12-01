# Laboratory Work 13 · Variant 2

I calculated the platform-thread ceiling before the benchmark: 20 Tomcat request threads / 0.250 s = **80 requests/s**. Each request in this experiment occupies a platform worker for at least 250 ms. The warm-up uses 500 requests at concurrency 50. Each measured run uses 2,000 requests at concurrency 200.

I ran oha 1.17.0 over loopback on a single Linux x86-64 cloud machine with a four-CPU quota and JDK 25.0.5. Both Lab 13 projects target Java 21 and use Spring Boot 4.1.1. I used four JVM processors and four Netty event-loop workers. I ran each workload once after its own warm-up and completed each measurement before starting the next. The secondary catalogue JVM was HTTP-idle during the first two trials and shut down after recording its second scheduled run. Errors count requests that did not return HTTP 200, including transport errors.

| Configuration | Concurrency | req/s | p50 (ms) | p99 (ms) | Errors |
| --- | ---: | ---: | ---: | ---: | ---: |
| MVC · platform pool (20) | 200 | 79.43 | 2763.26 | 3544.76 | 0 |
| MVC · virtual threads | 200 | 716.51 | 252.56 | 300.11 | 0 |
| WebFlux · Mono.delay | 200 | 768.94 | 251.40 | 305.94 | 0 |
| WebFlux · sleep on event loop | 200 | 15.87 | 2758.70 | 124783.92 | 0 |
| WebFlux · sleep on boundedElastic | 200 | 156.53 | 1251.66 | 1502.61 | 0 |

## My interpretation

1. The platform pool reached 79.43 req/s at concurrency 200, close to the 80 req/s ceiling from Little’s law, because each sleeping request occupies one of the 20 workers.
2. At the same concurrency, virtual threads achieved 716.51 req/s by releasing carrier threads during sleep, and the client-side ceiling of about 200 / 0.250 = 800 req/s still applies.
3. With `Mono.delay`, WebFlux reached 768.94 req/s at concurrency 200 because the timer leaves Netty free to handle I/O while the request waits.
4. Blocking four Netty workers predicts roughly 4 / 0.250 = 16 req/s, which explains the observed 15.87 req/s at concurrency 200 and the long tail from queued requests.
5. Moving the sleep to `boundedElastic` recovered 156.53 req/s at concurrency 200, near the 40 / 0.250 = 160 req/s ceiling of the default blocking-worker cap on a four-processor JVM.

The blocking run surprised me. Its median was about 2.76 seconds, but its p99 was about 124.78 seconds, nearly the full run. I suspect some persistent connections were processed repeatedly while others waited behind work on their assigned event loops. I did not capture per-connection traces, so this is a hypothesis about the tail.

## Functional evidence

- I saw one book SELECT on the first GET, zero on the repeated GET, and one on the GET after editing the title. Redis returned `books::1` with a TTL of 600 seconds and Actuator reported `org.springframework.data.redis.cache.DefaultRedisCacheWriter`. Redis returned TTL `-2` after each successful update and delete, and the GET after deletion returned HTTP 404.
- I measured 2.015165 s synchronously, 6.403 ms through the async proxy, and 2.012778 s for self-invocation. The accepted request returned HTTP 202, and its refresh ran on `async-1`.
- I observed two scheduled runs 60.005 seconds apart on `sched-1`. The first removed one expired row and the second removed zero.
- I ran the 20 Lab 12 checks, including PostgreSQL in Testcontainers, and the root application test. Both Lab 13 projects built and started.

[Runbook](lab13.md) · [Raw oha output](lab13-benchmark.json) · [Report with screenshots](lab13-report/Laboratory_Work_13_Report_EN.pdf)
