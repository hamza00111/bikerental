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
    /**
     * Constructor for creating new events (business logic).
     * Automatically extracts correlationId and causationId from EventContext.
     *
     * @param aggregateId the user ID
     */
    protected UserEvent(String aggregateId) {
        super(aggregateId);
    }

    /**
     * Constructor for Jackson deserialization from event store.
     *
     * @param eventId       the unique event ID
     * @param aggregateId   the user ID
     * @param occurredOn    when the event occurred
     * @param eventVersion  the event version number
     * @param correlationId the correlation ID (null for old events)
     * @param causationId   the causation ID (null for root events)
     */
    protected UserEvent(String eventId, String aggregateId, LocalDateTime occurredOn, int eventVersion,
                        String correlationId, String causationId) {
        super(eventId, aggregateId, occurredOn, eventVersion, correlationId, causationId);
    }

    /**
     * Returns the aggregate type for all user events.
     *
     * @return "User"
     */
    @Override
    public String getAggregateType() {
        return "User";
    }
}
