package com.tasktracker.persistence;

import com.tasktracker.config.AwsClients;
import com.tasktracker.config.Environment;
import com.tasktracker.model.Reminder;
import com.tasktracker.model.ReminderStatus;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class ReminderPersistence {

    public void saveReminder(Reminder reminder) {
        // Save to DynamoDB
        AwsClients.dynamoDb().putItem(PutItemRequest.builder()
                .tableName(Environment.TABLE_NAME)
                .item(toMap(reminder))
                .build());
    }

    public void updateReminderStatus(List<Reminder> reminders, ReminderStatus newStatus) {
        reminders.forEach(reminder -> {
            AwsClients.dynamoDb().updateItem(UpdateItemRequest.builder()
                    .tableName(Environment.TABLE_NAME)
                    .key(Map.of("id", str(reminder.id())))
                    .updateExpression("SET reminderStatus = :newStatus")
                    .expressionAttributeValues(Map.of(":newStatus", str(newStatus.name())))
                    .build());
                }
        );
    }

    public List<Reminder> readCurrentDayReminders() {
        return readReminders(LocalDate.now(), ReminderStatus.REMINDED);
    }

    public List<Reminder> readNextDayReminders() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        return readReminders(tomorrow, ReminderStatus.CREATED);
    }

    protected List<Reminder> readReminders(LocalDate date, ReminderStatus status) {

        QueryRequest request = QueryRequest.builder()
                .tableName(Environment.TABLE_NAME)
                .indexName(Environment.GSI_NAME) // the GSI name
                .keyConditionExpression("reminderStatus = :status AND reminderDate = :date")
                .expressionAttributeValues(Map.of(
                        ":status", str(status.name()),
                        ":date", str(date.toString())))
                .build();

        return AwsClients.dynamoDb()
                .query(request)
                .items()
                .stream()
                .map(this::fromMap)
                .toList();
    }


    private AttributeValue str(String value) {
        return AttributeValue.builder().s(value).build();
    }

    private Map<String, AttributeValue> toMap(Reminder reminder) {
        return Map.of(
                "id", str(reminder.id()),
                "title", str(reminder.title()),
                "reminderDate", str(reminder.reminderDate().toString()),
                "reminderStatus", str(reminder.reminderStatus()),
                "createdAt", str(reminder.createdAt().toString())
        );
    }

    protected Reminder fromMap(Map<String, AttributeValue> item) {
        return new Reminder(
                item.get("id").s(),
                item.get("title").s(),
                LocalDate.parse(item.get("reminderDate").s()),
                item.get("reminderStatus").s(),
                LocalDateTime.parse(item.get("createdAt").s())
        );
    }

}
