package com.library.loan;

import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock LoanRepository repository;
    @Mock BookClient bookClient;
    @Mock EventPublisher publisher;
    @InjectMocks LoanService service;

    @Test
    void borrow_unknownBook_returns404() {
        Request req = Request.create(Request.HttpMethod.GET, "/books/9", Map.of(), null, StandardCharsets.UTF_8, null);
        when(bookClient.getBook(9L)).thenThrow(new FeignException.NotFound("nf", req, null, Collections.emptyMap()));
        ApiException ex = assertThrows(ApiException.class, () -> service.borrow(new LoanRequest(9L, "Sara")));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void borrow_noStock_returns409() {
        when(bookClient.getBook(1L)).thenReturn(new BookDto(1L, "T", "A", 0));
        ApiException ex = assertThrows(ApiException.class, () -> service.borrow(new LoanRequest(1L, "Sara")));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void borrow_ok_createsLoan() {
        when(bookClient.getBook(1L)).thenReturn(new BookDto(1L, "T", "A", 2));
        when(repository.save(any(Loan.class))).thenAnswer(i -> i.getArgument(0));
        Loan loan = service.borrow(new LoanRequest(1L, "Sara"));
        assertEquals(LoanStatus.EN_COURS, loan.getStatus());
    }

    @Test
    void giveBack_alreadyReturned_returns409() {
        Loan l = new Loan();
        l.setStatus(LoanStatus.RENDU);
        when(repository.findById(1L)).thenReturn(Optional.of(l));
        ApiException ex = assertThrows(ApiException.class, () -> service.giveBack(1L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }
}
