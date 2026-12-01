package kz.iitu.testinglab;

final class TaskNotFoundException extends RuntimeException {
    TaskNotFoundException(long id) {
        super("Task " + id + " was not found");
    }
}
