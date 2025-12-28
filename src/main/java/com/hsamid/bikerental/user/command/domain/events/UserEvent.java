package com.hsamid.bikerental.user.command.domain.events;

import com.hsamid.bikerental.common.domain.DomainEvent;

import java.time.LocalDateTime;

public sealed abstract class UserEvent extends DomainEvent
    permits
        UserRegisteredEvent,
        VerificationTokenGeneratedEvent,
        UserEmailVerifiedEvent,
        VerificationEmailSentEvent
{
    protected UserEvent(String aggregateId) {
        super(aggregateId);
    }

    protected UserEvent(String eventId, String aggregateId, LocalDateTime occurredOn, int eventVersion,
                        String correlationId, String causationId) {
        super(eventId, aggregateId, occurredOn, eventVersion, correlationId, causationId);
    }
}
