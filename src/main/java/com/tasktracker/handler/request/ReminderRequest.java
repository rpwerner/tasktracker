package com.tasktracker.handler.request;

import java.time.LocalDate;

public record ReminderRequest(String title, LocalDate reminderDate) { }
