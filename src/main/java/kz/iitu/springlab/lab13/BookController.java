package kz.iitu.springlab.lab13;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Profile("lab13")
@RestController
@RequestMapping("/api/books")
class BookController {
    private final BookService books;

    BookController(BookService books) {
        this.books = books;
    }

    @GetMapping("/{id}")
    BookDto byId(@PathVariable long id) {
        return books.byId(id);
    }

    @PutMapping("/{id}")
    BookDto update(@PathVariable long id, @RequestBody RenameBook change) {
        if (change.title() == null || change.title().isBlank() || change.title().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A title of 1 to 255 characters is required");
        }
        return books.update(id, change.title().strip());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        books.delete(id);
    }

    record RenameBook(String title) {
    }
}
