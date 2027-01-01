package com.patika.atm.service.event;

import java.time.LocalDateTime;

public record CustomerRegisteredEvent(
        Long customerId,
        String username,
        String fullName,
        String email,
        LocalDateTime registeredAt
) {
}
