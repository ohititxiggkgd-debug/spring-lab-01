package kz.iitu.txlab.account;

/** A CHECKED exception: by default Spring does NOT roll back for it. */
public class TransferFailedException extends Exception {

    public TransferFailedException(String message) {
        super(message);
    }
}
