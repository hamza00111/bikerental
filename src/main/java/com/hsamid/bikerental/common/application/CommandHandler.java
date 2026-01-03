package com.hsamid.bikerental.common.application;

import com.hsamid.bikerental.common.domain.AggregateRoot;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.messaging.EventBus;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
public abstract class CommandHandler<T> {

    protected final EventStore<T> eventStore;
    protected final EventBus eventBus;

    protected CommandHandler(EventStore<T> eventStore, EventBus eventBus) {
        this.eventStore = eventStore;
        this.eventBus = eventBus;
    }

    protected void persistAndPublishEvents(T aggregateId, AggregateRoot aggregateRoot, long expectedVersion) {
        List<DomainEvent> events = aggregateRoot.getUncommittedEvents();
        log.info("Generated {} events", events.size());

        eventStore.saveEvents(aggregateId, events, expectedVersion);
        log.info("Saved events of aggregate {} to event store", aggregateId);

        events.forEach(event -> {
            log.debug("Publishing event: {}", event.getClass().getSimpleName());
            eventBus.publish(event);
        });
        log.info("Published all events of aggregate {}", aggregateId);

        aggregateRoot.markEventsAsCommitted();
    }
}
