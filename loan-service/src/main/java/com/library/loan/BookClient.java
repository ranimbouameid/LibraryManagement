package com.library.loan;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

// Plus d'URL en dur : "book-service" est résolu via Eureka
@FeignClient(name = "book-service")
public interface BookClient {

    @GetMapping("/books/{id}")
    BookDto getBook(@PathVariable("id") Long id);

    @PutMapping("/books/{id}/stock")
    BookDto changeStock(@PathVariable("id") Long id, @RequestParam("delta") int delta);
}
