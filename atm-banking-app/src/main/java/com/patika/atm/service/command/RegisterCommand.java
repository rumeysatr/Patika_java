package com.patika.atm.service.command;

public record RegisterCommand(
        String fullName,
        String username,
        String email,
        String rawPassword
) {
}
