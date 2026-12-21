package com.aurenor.payments.adapter.inmemory;

import com.aurenor.payments.application.port.AuditLog;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public class InMemoryAuditLog implements AuditLog {

    private final List<Entry> entries = new CopyOnWriteArrayList<>();

    @Override
    public void append(Entry entry) {
        entries.add(entry);
    }

    @Override
    public List<Entry> forPayment(UUID paymentId) {
        return entries.stream().filter(e -> e.paymentId().equals(paymentId)).toList();
    }

    public List<Entry> all() {
        return List.copyOf(entries);
    }
}
