package com.aurenor.payments.validation;

import java.util.Optional;

/** Port: looks up Aurenor's own deposit accounts. Backed by the database in the running service. */
public interface AccountDirectory {

    Optional<InternalAccount> find(String accountNumber);
}
