package kz.iitu.txlab.web;

import kz.iitu.txlab.account.Account;
import kz.iitu.txlab.account.AccountRepository;
import kz.iitu.txlab.account.TransferService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AccountController {

    private final AccountRepository accounts;
    private final TransferService transfers;

    public AccountController(AccountRepository accounts, TransferService transfers) {
        this.accounts = accounts;
        this.transfers = transfers;
    }

    @GetMapping("/accounts")
    public List<AccountView> list() {
        return accounts.findAll().stream()
                .map(a -> new AccountView(a.getId(), a.getOwnerName(), a.getBalance(), a.getStatus(), a.getVersion()))
                .toList();
    }

    @PostMapping("/transfers")
    public List<AccountView> transfer(@RequestBody TransferRequest request) {
        transfers.transfer(request.fromId(), request.toId(), request.amount());
        return list();
    }

    @ExceptionHandler({IllegalStateException.class, IllegalArgumentException.class})
    ProblemDetail badTransfer(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    /** Task D: a lost-update attempt is reported as a conflict, never silently applied. */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail conflict(ObjectOptimisticLockingFailureException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "The account was changed by someone else; reload it and try again");
    }

    public record TransferRequest(Long fromId, Long toId, BigDecimal amount) { }

    public record AccountView(Long id, String owner, BigDecimal balance, String status, Long version) { }
}
