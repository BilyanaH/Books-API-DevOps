package com.devops.books.service;


import com.devops.books.exception.BookNotFoundException;
import com.devops.books.model.Book;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class BookService {

    private final Map<Long, Book> books = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    public BookService() {
        create("Под игото", "Иван Вазов");
        create("Тютюн", "Димитър Димов");
    }

    public List<Book> getAll() {
        return books.values().stream()
                .sorted(Comparator.comparingLong(Book::id))
                .toList();
    }

    public List<Book> getUnread() {
        return getAll().stream()
                .filter(book -> !book.read())
                .toList();
    }

    public Book getById(long id) {
        Book book = books.get(id);
        if (book == null) {
            throw new BookNotFoundException(id);
        }
        return book;
    }

    public Book create(String title, String author) {
        Book book = new Book(nextId.getAndIncrement(), title, author, false);
        books.put(book.id(), book);
        return book;
    }

    public Book markAsRead(long id) {
        Book old = getById(id);
        Book updated = new Book(old.id(), old.title(), old.author(), true);
        books.put(id, updated);
        return updated;
    }

    public void delete(long id) {
        if (books.remove(id) == null) {
            throw new BookNotFoundException(id);
        }
    }
}
