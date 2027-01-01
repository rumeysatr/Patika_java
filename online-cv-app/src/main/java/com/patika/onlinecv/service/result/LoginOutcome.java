package com.patika.onlinecv.service.result;

/**
 * Result of a failed login attempt. {@code remainingAttempts} is null when the username
 * does not belong to any CV user (we do not leak account existence).
 */
public record LoginOutcome(
        Integer remainingAttempts,
        boolean blocked
) {
}
