package kz.iitu.testinglab;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TaskHttpTest {
    @Autowired
    private TestRestTemplate http;

    @Test
    void createsTwoVariantTasksAndReadsEachOverRealHttp() {
        var first = http.postForEntity("/api/tasks", Map.of("title", "1+1=2"), JsonNode.class);
        var second = http.postForEntity("/api/tasks", Map.of("title", "1+1=2"), JsonNode.class);

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(first.getBody().path("title").asText()).isEqualTo("1+1=2");
        assertThat(second.getBody().path("title").asText()).isEqualTo("1+1=2");
        long firstId = first.getBody().path("id").asLong();
        long secondId = second.getBody().path("id").asLong();
        assertThat(firstId).isPositive().isNotEqualTo(secondId);
        assertThat(secondId).isPositive();
        assertThat(first.getHeaders().getLocation()).hasPath("/api/tasks/" + firstId);
        assertThat(second.getHeaders().getLocation()).hasPath("/api/tasks/" + secondId);

        for (long id : new long[]{firstId, secondId}) {
            var fetched = http.getForEntity("/api/tasks/{id}", JsonNode.class, id);
            assertThat(fetched.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(fetched.getBody().path("title").asText()).isEqualTo("1+1=2");
            assertThat(fetched.getBody().path("id").asLong()).isEqualTo(id);
            assertThat(fetched.getBody().path("completed").booleanValue()).isFalse();
        }

        var listed = http.getForEntity("/api/tasks", JsonNode.class);
        assertThat(listed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listed.getBody()).extracting(task -> task.path("id").asLong())
                .contains(firstId, secondId);
    }
}
