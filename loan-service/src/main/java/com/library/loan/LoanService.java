package com.library.loan;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class LoanService {

    private final LoanRepository repository;
    private final BookClient bookClient;
    private final EventPublisher publisher;

    public LoanService(LoanRepository repository, BookClient bookClient, EventPublisher publisher) {
        this.repository = repository;
        this.bookClient = bookClient;
        this.publisher = publisher;
    }

    public List<Loan> findAll() {
        return repository.findAll();
    }

    /** ADMIN : tous les emprunts. Un utilisateur : uniquement les siens. */
    public List<Loan> findAll(String user, boolean admin) {
        return isPrivileged(user, admin) ? repository.findAll() : repository.findByBorrowerNameIgnoreCase(user);
    }

    // Sans identité (appel direct au service, hors gateway) : pas de restriction.
    private boolean isPrivileged(String user, boolean admin) {
        return admin || user == null || user.isBlank();
    }

    private void checkOwner(Loan loan, String user, boolean admin) {
        if (!isPrivileged(user, admin) && !user.equalsIgnoreCase(loan.getBorrowerName())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cet emprunt ne vous appartient pas");
        }
    }

    /** Scénario synchrone n°3 : détails d'un emprunt + infos du livre (appel Feign). */
    public LoanDetails details(Long id) {
        return details(id, null, false);
    }

    public LoanDetails details(Long id, String user, boolean admin) {
        Loan loan = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Emprunt introuvable avec l'id " + id));
        checkOwner(loan, user, admin);
        return new LoanDetails(loan, fetchBook(loan.getBookId()));
    }

    public Loan borrow(LoanRequest request) {
        return borrow(request, null);
    }

    /** L'emprunteur est l'utilisateur authentifié (pas le nom saisi dans le formulaire). */
    public Loan borrow(LoanRequest request, String user) {
        String borrower = (user == null || user.isBlank()) ? request.borrowerName() : user;
        // Scénario synchrone n°1 : vérifier le livre
        BookDto book = fetchBook(request.bookId());

        if (book.stock() <= 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Stock épuisé pour « " + book.title() + " »");
        }

        // Scénario synchrone n°2 : décrémenter le stock
        updateStock(request.bookId(), -1);

        Loan loan = new Loan();
        loan.setBookId(request.bookId());
        loan.setBorrowerName(borrower);
        loan.setLoanDate(LocalDate.now());
        loan.setStatus(LoanStatus.EN_COURS);
        loan = repository.save(loan);

        // Communication asynchrone : événements RabbitMQ
        publisher.publish(EventPublisher.LOAN_CREATED, event("loan.created", loan, book.title()));
        if (book.stock() - 1 == 0) {
            publisher.publish(EventPublisher.BOOK_OUT_OF_STOCK, event("book.out-of-stock", loan, book.title()));
        }
        return loan;
    }

    public Loan giveBack(Long id) {
        return giveBack(id, null, false);
    }

    public Loan giveBack(Long id, String user, boolean admin) {
        Loan loan = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Emprunt introuvable avec l'id " + id));
        checkOwner(loan, user, admin);
        if (loan.getStatus() == LoanStatus.RENDU) {
            throw new ApiException(HttpStatus.CONFLICT, "Ce livre a déjà été rendu");
        }
        BookDto book = updateStock(loan.getBookId(), +1);
        loan.setStatus(LoanStatus.RENDU);
        loan.setReturnDate(LocalDate.now());
        loan = repository.save(loan);

        String title = book != null ? book.title() : "Livre n°" + loan.getBookId();
        publisher.publish(EventPublisher.LOAN_RETURNED, event("loan.returned", loan, title));
        return loan;
    }

    private LoanEvent event(String type, Loan loan, String bookTitle) {
        return new LoanEvent(type, loan.getId(), loan.getBookId(), bookTitle,
                loan.getBorrowerName(), Instant.now().toString());
    }

    private BookDto fetchBook(Long bookId) {
        try {
            return bookClient.getBook(bookId);
        } catch (FeignException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Livre introuvable avec l'id " + bookId);
        } catch (FeignException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "book-service indisponible : " + e.getMessage());
        }
    }

    private BookDto updateStock(Long bookId, int delta) {
        try {
            return bookClient.changeStock(bookId, delta);
        } catch (FeignException.Conflict e) {
            throw new ApiException(HttpStatus.CONFLICT, "Stock insuffisant");
        } catch (FeignException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Livre introuvable avec l'id " + bookId);
        } catch (FeignException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "book-service indisponible : " + e.getMessage());
        }
    }
}
