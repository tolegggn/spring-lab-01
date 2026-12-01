package kz.iitu.testinglab;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {
    @Mock
    private TaskRepository repository;

    private TaskService service;

    @BeforeEach
    void setUp() {
        service = new TaskService(repository);
    }

    @Test
    void createsAnIncompleteTaskAndSavesIt() {
        when(repository.save(any(Task.class))).thenAnswer(call -> call.getArgument(0));

        Task result = service.create("  1+1=2  ");

        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(repository).save(saved.capture());
        assertSame(result, saved.getValue());
        assertEquals("1+1=2", result.getTitle());
        assertFalse(result.isCompleted());
        assertNotNull(result.getCreatedAt());
    }

    @Test
    void findsAnExistingTask() {
        Task existing = new Task("1+1=2");
        when(repository.findById(7L)).thenReturn(Optional.of(existing));

        assertSame(existing, service.find(7L));
        verify(repository).findById(7L);
    }

    @Test
    void reportsAUsefulMessageForAMissingTask() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        TaskNotFoundException error = assertThrows(TaskNotFoundException.class, () -> service.find(99L));
        assertEquals("Task 99 was not found", error.getMessage());
        verify(repository).findById(99L);
    }

    @Test
    void listsTasksInIdOrder() {
        List<Task> ordered = List.of(new Task("First"), new Task("Second"));
        when(repository.findAll(Sort.by("id"))).thenReturn(ordered);

        assertEquals(ordered, service.list());
    }

    @Test
    void savesAChangedCompletionStatus() {
        Task existing = new Task("1+1=2");
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        assertTrue(service.setCompletion(7L, true).isCompleted());
        verify(repository).save(existing);
    }

    @Test
    void deletesAnExistingTask() {
        when(repository.deleteMatchingId(7L)).thenReturn(1);

        assertDoesNotThrow(() -> service.delete(7L));
        verify(repository).deleteMatchingId(7L);
    }

    @Test
    void leavesAnUnchangedCompletionStatusUnsaved() {
        Task existing = new Task("1+1=2");
        when(repository.findById(7L)).thenReturn(Optional.of(existing));

        assertSame(existing, service.setCompletion(7L, false));
        verify(repository, never()).save(any(Task.class));
    }

    @Test
    void reportsNotFoundWhenDeleteAffectsNoRows() {
        when(repository.deleteMatchingId(99L)).thenReturn(0);

        TaskNotFoundException error = assertThrows(TaskNotFoundException.class, () -> service.delete(99L));
        assertEquals("Task 99 was not found", error.getMessage());
        verify(repository).deleteMatchingId(99L);
    }
}
