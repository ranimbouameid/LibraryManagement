package com.library.book;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock BookRepository repository;
    @InjectMocks BookService service;

    @Test
    void findById_unknown_throwsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(BookNotFoundException.class, () -> service.findById(99L));
    }

    @Test
    void changeStock_belowZero_throwsInsufficientStock() {
        when(repository.findById(1L)).thenReturn(Optional.of(new Book(1L, "T", "A", 0)));
        assertThrows(InsufficientStockException.class, () -> service.changeStock(1L, -1));
    }

    @Test
    void changeStock_decrement_updatesStock() {
        when(repository.findById(1L)).thenReturn(Optional.of(new Book(1L, "T", "A", 2)));
        when(repository.save(any(Book.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals(1, service.changeStock(1L, -1).getStock());
    }
}
