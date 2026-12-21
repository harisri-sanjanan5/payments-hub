package com.aurenor.payments.domain;

import java.util.Objects;

/**
 * Who performed an action. Agents are first-class actors so that every
 * agent action is attributable in the audit trail and can be separated
 * from human approval (maker-checker).
 */
public record Actor(String id, Type type) {

    public enum Type { HUMAN, AGENT, SYSTEM }

    public static final Actor SYSTEM = new Actor("payments-hub", Type.SYSTEM);

    public Actor {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
    }

    public static Actor human(String id) {
        return new Actor(id, Type.HUMAN);
    }

    public static Actor agent(String id) {
        return new Actor(id, Type.AGENT);
    }

    @Override
    public String toString() {
        return type.name().toLowerCase() + ":" + id;
    }
}
