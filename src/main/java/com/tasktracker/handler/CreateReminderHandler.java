package com.tasktracker.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tasktracker.handler.request.ReminderRequest;
import com.tasktracker.model.Reminder;
import com.tasktracker.model.ReminderStatus;
import com.tasktracker.persistence.ReminderPersistence;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static com.tasktracker.handler.HandlerUtil.response;

public class CreateReminderHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private static final ReminderPersistence PERSISTENCE = new ReminderPersistence();
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    @Override
    public APIGatewayProxyResponseEvent handleRequest(
            APIGatewayProxyRequestEvent event, Context context) {

        try {
            // Parse request body into reminder request
            ReminderRequest request = objectMapper.readValue(event.getBody(), ReminderRequest.class);

            if (request.title() == null || request.title().isBlank()) {
                return response(400, "Title is required");
            }
            if (request.reminderDate() == null) {
                return response(400, "Reminder date is required");
            }
            if (request.reminderDate().isBefore(LocalDate.now())) {
                return response(400, "Reminder date cannot be in the past");
            }

            // Build reminder
            Reminder reminder = new Reminder(
                    UUID.randomUUID().toString(),
                    request.title(),
                    request.reminderDate(),
                    ReminderStatus.CREATED.name(),
                    LocalDateTime.now()
            );

            PERSISTENCE.saveReminder(reminder);

            context.getLogger().log("Reminder saved: " + reminder.id());

            return response(201, "Reminder created with id: " + reminder.id());

        } catch (Exception e) {
            context.getLogger().log("Error: " + e.getMessage());
            return response(500, "Internal server error");
        }
    }
}
