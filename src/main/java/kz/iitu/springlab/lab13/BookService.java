package kz.iitu.springlab.lab13;

import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("lab13")
@CacheConfig(cacheNames = "books")
@Transactional(readOnly = true)
public class BookService {
    private final BookRepository books;

    public BookService(BookRepository books) {
        this.books = books;
    }

    @Cacheable(key = "#id")
    public BookDto byId(long id) {
        return requireBook(id).toDto();
    }

    @Transactional
    @CacheEvict(key = "#id")
    public BookDto update(long id, String title) {
        Book book = requireBook(id);
        book.rename(title);
        return book.toDto();
    }

    @Transactional
    @CacheEvict(key = "#id")
    public void delete(long id) {
        books.delete(requireBook(id));
    }

    private Book requireBook(long id) {
        return books.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
    }
}
