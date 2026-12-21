package com.aurenor.payments.adapter.inmemory;

import com.aurenor.payments.validation.AccountDirectory;
import com.aurenor.payments.validation.InternalAccount;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryAccountDirectory implements AccountDirectory {

    private final Map<String, InternalAccount> accounts = new ConcurrentHashMap<>();

    public InMemoryAccountDirectory add(InternalAccount account) {
        accounts.put(account.accountNumber(), account);
        return this;
    }

    @Override
    public Optional<InternalAccount> find(String accountNumber) {
        return Optional.ofNullable(accounts.get(accountNumber));
    }
}
