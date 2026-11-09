package com.library.loan;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class LoanService {

    private final LoanRepository repository;
    private final BookClient bookClient;

    public LoanService(LoanRepository repository, BookClient bookClient) {
        this.repository = repository;
        this.bookClient = bookClient;
    }

    public List<Loan> findAll() {
        return repository.findAll();
    }

    public Loan borrow(LoanRequest request) {
        BookDto book;
        try {
            book = bookClient.getBook(request.bookId());
        } catch (FeignException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Livre introuvable avec l'id " + request.bookId());
        } catch (FeignException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "book-service indisponible");
        }

        if (book.stock() <= 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Stock épuisé pour « " + book.title() + " »");
        }

        updateStock(request.bookId(), -1);

        Loan loan = new Loan();
        loan.setBookId(request.bookId());
        loan.setBorrowerName(request.borrowerName());
        loan.setLoanDate(LocalDate.now());
        loan.setStatus(LoanStatus.EN_COURS);
        return repository.save(loan);
    }

    public Loan giveBack(Long id) {
        Loan loan = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Emprunt introuvable avec l'id " + id));
        if (loan.getStatus() == LoanStatus.RENDU) {
            throw new ApiException(HttpStatus.CONFLICT, "Ce livre a déjà été rendu");
        }
        updateStock(loan.getBookId(), +1);
        loan.setStatus(LoanStatus.RENDU);
        loan.setReturnDate(LocalDate.now());
        return repository.save(loan);
    }

    private void updateStock(Long bookId, int delta) {
        try {
            bookClient.changeStock(bookId, delta);
        } catch (FeignException.Conflict e) {
            throw new ApiException(HttpStatus.CONFLICT, "Stock insuffisant");
        } catch (FeignException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Livre introuvable avec l'id " + bookId);
        } catch (FeignException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "book-service indisponible");
        }
    }
}
