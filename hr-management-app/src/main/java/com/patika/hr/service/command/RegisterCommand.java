package com.patika.hr.service.command;

import com.patika.hr.domain.enums.Department;

public record RegisterCommand(
        String fullName,
        String username,
        String email,
        Department department,
        String position,
        String rawPassword
) {
}
