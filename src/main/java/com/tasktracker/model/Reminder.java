package com.tasktracker.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record Reminder(
        String id,
        String title,
        LocalDate reminderDate,
        String reminderStatus,
        LocalDateTime createdAt
) {}
