package kz.iitu.testinglab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class TaskRepositoryTest {
    @Autowired
    private TaskRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void roundTripsTwoTasksWithTheSameVariantTitle() {
        Task first = new Task("1+1=2");
        Task second = new Task("1+1=2");
        second.setCompleted(true);
        repository.saveAllAndFlush(List.of(first, second));
        entityManager.clear();

        assertThat(repository.findAll(Sort.by("id"))).satisfiesExactly(
                stored -> assertStored(stored, first.getId(), false),
                stored -> assertStored(stored, second.getId(), true));
    }

    @Test
    void bulkDeleteReturnsTheAffectedRowCount() {
        long id = repository.saveAndFlush(new Task("1+1=2")).getId();

        assertThat(repository.deleteMatchingId(id)).isEqualTo(1);
        assertThat(repository.findById(id)).isEmpty();
        assertThat(repository.deleteMatchingId(id)).isZero();
    }

    private void assertStored(Task task, Long id, boolean completed) {
        assertThat(task.getId()).isEqualTo(id);
        assertThat(task.getTitle()).isEqualTo("1+1=2");
        assertThat(task.isCompleted()).isEqualTo(completed);
        assertThat(task.getCreatedAt()).isNotNull();
    }
}
