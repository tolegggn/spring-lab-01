package kz.iitu.testinglab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
class TaskControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TaskService service;

    @Test
    void listsTasksAsJson() throws Exception {
        when(service.list()).thenReturn(List.of(task(7L)));

        mvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].title").value("1+1=2"))
                .andExpect(jsonPath("$[0].completed").value(false));
    }

    @Test
    void readsATaskById() throws Exception {
        when(service.find(7L)).thenReturn(task(7L));

        mvc.perform(get("/api/tasks/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.createdAt").isString());
    }

    @Test
    void createsATaskAndReturnsItsLocation() throws Exception {
        when(service.create("1+1=2")).thenReturn(task(7L));

        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"1+1=2\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/tasks/7"))
                .andExpect(jsonPath("$.title").value("1+1=2"))
                .andExpect(jsonPath("$.completed").value(false));
    }

    @Test
    void rejectsBlankTitles() throws Exception {
        mvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void mapsMissingTasksToProblemDetails() throws Exception {
        when(service.find(99L)).thenThrow(new TaskNotFoundException(99L));

        mvc.perform(get("/api/tasks/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Task 99 was not found"));
    }

    @Test
    void changesCompletion() throws Exception {
        Task completed = task(7L);
        completed.setCompleted(true);
        when(service.setCompletion(7L, true)).thenReturn(completed);

        mvc.perform(patch("/api/tasks/7").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));
    }

    @Test
    void rejectsMissingCompletionFlag() throws Exception {
        mvc.perform(patch("/api/tasks/7").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void deletesATaskWithNoResponseBody() throws Exception {
        mvc.perform(delete("/api/tasks/7"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(service).delete(7L);
    }

    private Task task(long id) {
        Task task = new Task("1+1=2");
        ReflectionTestUtils.setField(task, "id", id);
        return task;
    }
}
