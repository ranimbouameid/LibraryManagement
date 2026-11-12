package com.library.loan;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

    // X-User-Name / X-User-Admin sont ajoutés par la gateway à partir du token JWT

    @GetMapping
    @Operation(summary = "Lister les emprunts (ADMIN : tous ; utilisateur : les siens)")
    public List<Loan> list(@Parameter(hidden = true) @RequestHeader(value = "X-User-Name", required = false) String user,
                           @Parameter(hidden = true) @RequestHeader(value = "X-User-Admin", defaultValue = "false") boolean admin) {
        return service.findAll(user, admin);
    }

    @GetMapping("/{id}/details")
    @Operation(summary = "Détails d'un emprunt avec les infos du livre (appel Feign vers book-service)")
    public LoanDetails details(@PathVariable Long id,
                               @Parameter(hidden = true) @RequestHeader(value = "X-User-Name", required = false) String user,
                               @Parameter(hidden = true) @RequestHeader(value = "X-User-Admin", defaultValue = "false") boolean admin) {
        return service.details(id, user, admin);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Emprunter un livre (404 livre inconnu, 409 stock épuisé). Publie un événement RabbitMQ")
    public Loan borrow(@Valid @RequestBody LoanRequest request,
                       @Parameter(hidden = true) @RequestHeader(value = "X-User-Name", required = false) String user) {
        return service.borrow(request, user);
    }

    @PutMapping("/{id}/return")
    @Operation(summary = "Rendre un livre (404 inconnu, 403 si l'emprunt est à quelqu'un d'autre, 409 déjà rendu)")
    public Loan giveBack(@PathVariable Long id,
                         @Parameter(hidden = true) @RequestHeader(value = "X-User-Name", required = false) String user,
                         @Parameter(hidden = true) @RequestHeader(value = "X-User-Admin", defaultValue = "false") boolean admin) {
        return service.giveBack(id, user, admin);
    }
}
