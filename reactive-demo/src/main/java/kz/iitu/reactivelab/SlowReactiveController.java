package kz.iitu.reactivelab;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.Map;

@RestController
class SlowReactiveController {
    private static final Duration DELAY = Duration.ofMillis(250);

    @GetMapping("/slow")
    Mono<Map<String, Object>> nonBlocking() {
        return Mono.delay(DELAY).map(ignored -> response());
    }

    @GetMapping("/blocking")
    Mono<Map<String, Object>> blocking() throws InterruptedException {
        return Mono.just(waitAndRespond());
    }

    @GetMapping("/blocking-offloaded")
    Mono<Map<String, Object>> offloaded() {
        return Mono.fromCallable(this::waitAndRespond)
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Map<String, Object> waitAndRespond() throws InterruptedException {
        Thread.sleep(DELAY);
        return response();
    }

    private Map<String, Object> response() {
        return Map.of("ok", true, "thread", Thread.currentThread().getName());
    }
}
