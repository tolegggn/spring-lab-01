package kz.iitu.springlab.lab13;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;

    protected Book() {
    }

    Book(String title) {
        this.title = title;
    }

    void rename(String title) {
        this.title = title;
    }

    BookDto toDto() {
        return new BookDto(id, title);
    }
}
