package com.hsamid.bikerental.common.messaging.dlq;

/**
 * Status of a failed projection in the Dead Letter Queue.
 * Tracks the lifecycle of failed event processing.
 */
public enum DLQStatus {
    /**
     * Event failed and is waiting for retry.
     */
    PENDING,

    /**
     * Event is currently being retried.
     */
    RETRYING,

    /**
     * Event was successfully processed after retry or manually marked as resolved.
     */
    RESOLVED,

    /**
     * Event processing abandoned after max retries or manual intervention.
     */
    ABANDONED
}
