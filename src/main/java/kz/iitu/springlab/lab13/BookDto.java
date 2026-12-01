package kz.iitu.springlab.lab13;

import java.io.Serializable;

public record BookDto(long id, String title) implements Serializable {
}
