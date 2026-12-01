package kz.iitu.testinglab;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, Long> {
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Task task where task.id = :id")
    int deleteMatchingId(@Param("id") long id);
}
