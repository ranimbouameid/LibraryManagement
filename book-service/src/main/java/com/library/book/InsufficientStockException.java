package com.library.book;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(Long id) {
        super("Stock insuffisant pour le livre " + id);
    }
}
