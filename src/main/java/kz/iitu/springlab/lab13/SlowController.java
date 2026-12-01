package kz.iitu.springlab.lab13;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;

@Profile("perf")
@RestController
class SlowController {
    @GetMapping("/api/slow")
    Map<String, Object> slow() throws InterruptedException {
        Thread.sleep(Duration.ofMillis(250));
        Thread worker = Thread.currentThread();
        return Map.of("ok", true, "thread", worker.toString(), "virtual", worker.isVirtual());
    }
}
