package com.hsamid.bikerental.bike.query.dlq;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hsamid.bikerental.common.alerting.AlertingService;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.common.messaging.dlq.DLQWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Bike context-specific DLQ writer.
 * Handles all bike projection failures, enabling independent bike service deployment.
 */
@Component("bikeDLQWriter")
@Slf4j
public class BikeDLQWriter implements DLQWriter {

    private final BikeFailedProjectionRepository repository;
    private final AlertingService alertingService;
    private final ObjectMapper objectMapper;

    public BikeDLQWriter(BikeFailedProjectionRepository repository,
                        AlertingService alertingService,
                        ObjectMapper objectMapper) {
        this.repository = repository;
        this.alertingService = alertingService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void saveFailedProjection(DomainEvent event, EventHandler<?> handler,
                                     Throwable exception, int retryCount, Long globalSequence) {
        try {
            String eventData = objectMapper.writeValueAsString(event);
            String stackTrace = getStackTrace(exception);

            BikeFailedProjection failedProjection = new BikeFailedProjection(
                event.getEventId(),
                globalSequence,
                event.getClass().getName(),
                event.getAggregateId(),
                event.getCorrelationId(),
                event.getCausationId(),
                handler.getClass().getName(),
                eventData,
                exception.getMessage(),
                stackTrace
            );

            failedProjection.setRetryCount(retryCount);

            repository.save(failedProjection);

            log.info("Sent bike event {} to DLQ. Global sequence: {}, Handler: {}",
                event.getEventId(), globalSequence, handler.getClass().getSimpleName());

        } catch (Exception e) {
            log.error("Failed to save bike event {} to DLQ. This is a critical error!", event.getEventId(), e);
            alertingService.sendCritical(
                "Bike DLQ Save Failure",
                String.format("Failed to save bike event %s to DLQ: %s", event.getEventId(), e.getMessage())
            );
        }
    }

    private String getStackTrace(Throwable throwable) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        return sw.toString();
    }
}
