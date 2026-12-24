package com.devops.books.service;

import com.devops.books.exception.BookNotFoundException;
import com.devops.books.model.Book;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookServiceTest {

    private BookService service;

    @BeforeEach
    void setUp() {
        service = new BookService();
    }

    @Test
    void getAllReturnsInitialBooks() {
        assertEquals(2, service.getAll().size());
    }

    @Test
    void createAddsUnreadBook() {
        Book book = service.create("Бай Ганьо", "Алеко Константинов");

        assertEquals("Бай Ганьо", book.title());
        assertEquals("Алеко Константинов", book.author());
        assertFalse(book.read());
        assertEquals(3, service.getAll().size());
    }

    @Test
    void getByIdReturnsBook() {
        assertEquals("Под игото", service.getById(1).title());
    }

    @Test
    void getByIdThrowsWhenBookIsMissing() {
        assertThrows(BookNotFoundException.class, () -> service.getById(99));
    }

    @Test
    void markAsReadChangesBook() {
        service.markAsRead(1);

        assertTrue(service.getById(1).read());
    }

    @Test
    void getUnreadSkipsReadBooks() {
        service.markAsRead(1);

        List<Book> unread = service.getUnread();

        assertEquals(1, unread.size());
        assertEquals(2, unread.getFirst().id());
    }

    @Test
    void deleteRemovesBook() {
        service.delete(1);

        assertThrows(BookNotFoundException.class, () -> service.getById(1));
    }

    @Test
    void deleteThrowsWhenBookIsMissing() {
        assertThrows(BookNotFoundException.class, () -> service.delete(99));
    }
}