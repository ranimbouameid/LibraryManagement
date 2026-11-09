package com.library.loan;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "book-service", url = "${book-service.url}")
public interface BookClient {

    @GetMapping("/books/{id}")
    BookDto getBook(@PathVariable("id") Long id);

    @PutMapping("/books/{id}/stock")
    BookDto changeStock(@PathVariable("id") Long id, @RequestParam("delta") int delta);
}
