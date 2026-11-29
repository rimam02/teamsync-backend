package com.teamsync.entity;

/**
 * Task lifecycle states combining SRS task statuses and the TeamSync UML Statechart.
 */
public enum TaskStatus {
    TO_DO,
    ASSIGNED,
    IN_PROGRESS,
    SUBMITTED_FOR_REVIEW,
    UNDER_REVIEW,
    REVISION_REQUESTED,
    APPROVED,
    DONE,
    CANCELLED;

    public boolean isCompleted() {
        return this == DONE || this == APPROVED;
    }

    public boolean isTerminal() {
        return this == DONE || this == CANCELLED;
    }
}
