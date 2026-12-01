package kz.iitu.testinglab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class TaskPostgresIT {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TaskService service;

    @Autowired
    private DataSource dataSource;

    @Test
    void writesAndReadsATaskUsingContainerizedPostgres() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
        }

        Task written = service.create("1+1=2");
        service.setCompletion(written.getId(), true);
        Task read = service.find(written.getId());

        assertThat(read.getId()).isEqualTo(written.getId());
        assertThat(read.getTitle()).isEqualTo("1+1=2");
        assertThat(read.isCompleted()).isTrue();
        assertThat(read.getCreatedAt()).isNotNull();
    }
}
