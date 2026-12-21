package com.aurenor.payments.adapter.inmemory;

import com.aurenor.payments.application.port.EventPublisher;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class RecordingEventPublisher implements EventPublisher {

    private final List<PaymentEvent> published = new CopyOnWriteArrayList<>();

    @Override
    public void publish(PaymentEvent event) {
        published.add(event);
    }

    public List<PaymentEvent> published() {
        return List.copyOf(published);
    }
}
