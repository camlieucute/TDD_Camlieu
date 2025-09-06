package org.example;

public interface BookRepository {
    Book findById(long id);
    void save(Book book);
}
