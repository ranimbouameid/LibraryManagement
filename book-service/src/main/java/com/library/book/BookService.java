package com.library.book;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BookService {

    private final BookRepository repository;

    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    public List<Book> findAll() {
        return repository.findAll();
    }

    public Book findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
    }

    public Book create(Book book) {
        book.setId(null);
        return repository.save(book);
    }

    public Book update(Long id, Book data) {
        Book book = findById(id);
        book.setTitle(data.getTitle());
        book.setAuthor(data.getAuthor());
        book.setStock(data.getStock());
        return repository.save(book);
    }

    public void delete(Long id) {
        findById(id);
        repository.deleteById(id);
    }

    @Transactional
    public Book changeStock(Long id, int delta) {
        Book book = findById(id);
        int newStock = book.getStock() + delta;
        if (newStock < 0) {
            throw new InsufficientStockException(id);
        }
        book.setStock(newStock);
        return repository.save(book);
    }
}
