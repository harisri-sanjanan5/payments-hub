package com.aurenor.payments.adapter.web;

import com.aurenor.payments.domain.Actor;

/**
 * Resolves the calling actor from request headers.
 *
 * Demo only: identity is asserted by the caller through X-Actor-Id / X-Actor-Type. In a real
 * deployment this comes from a verified OAuth2 access token issued by the bank's identity provider.
 */
final class ActorResolver {

    static final String ACTOR_ID_HEADER = "X-Actor-Id";
    static final String ACTOR_TYPE_HEADER = "X-Actor-Type";

    private ActorResolver() {
    }

    static Actor resolve(String actorId, String actorType) {
        String id = actorId == null || actorId.isBlank() ? "anonymous-api-client" : actorId.trim();
        Actor.Type type = actorType == null || actorType.isBlank()
                ? Actor.Type.HUMAN
                : Actor.Type.valueOf(actorType.trim().toUpperCase());
        return new Actor(id, type);
    }
}
