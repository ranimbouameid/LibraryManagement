package com.library.loan;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/loans")
@Tag(name = "Loans", description = "Emprunts et retours de livres")
public class LoanController {

    private final LoanService service;

    public LoanController(LoanService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lister les emprunts")
    public List<Loan> list() {
        return service.findAll();
    }

    @GetMapping("/{id}/details")
    @Operation(summary = "Détails d'un emprunt avec les infos du livre (appel Feign vers book-service)")
    public LoanDetails details(@PathVariable Long id) {
        return service.details(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Emprunter un livre (404 livre inconnu, 409 stock épuisé). Publie un événement RabbitMQ")
    public Loan borrow(@Valid @RequestBody LoanRequest request) {
        return service.borrow(request);
    }

    @PutMapping("/{id}/return")
    @Operation(summary = "Rendre un livre (404 emprunt inconnu, 409 déjà rendu). Publie un événement RabbitMQ")
    public Loan giveBack(@PathVariable Long id) {
        return service.giveBack(id);
    }
}
