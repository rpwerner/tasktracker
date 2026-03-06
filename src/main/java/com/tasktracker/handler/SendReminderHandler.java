package com.tasktracker.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.ScheduledEvent;
import com.tasktracker.model.Reminder;
import com.tasktracker.model.ReminderStatus;
import com.tasktracker.persistence.ReminderPersistence;
import com.tasktracker.service.SNSService;

import java.util.List;

public class SendReminderHandler implements RequestHandler<ScheduledEvent, Void> {

    private static final ReminderPersistence PERSISTENCE = new ReminderPersistence();
    private static final SNSService SNS_SERVICE = new SNSService();

    @Override
    public Void handleRequest(ScheduledEvent scheduledEvent, Context context) {

        try {
            List<Reminder> tomorrow = PERSISTENCE.readNextDayReminders();
            context.getLogger().log("Sending tomorrow's reminders ("+tomorrow.size()+")");
            sendAndUpdateReminders(tomorrow, ReminderStatus.REMINDED, "tomorrow");
            List<Reminder> today = PERSISTENCE.readCurrentDayReminders();
            context.getLogger().log("Sending today's reminders ("+today.size()+")");
            sendAndUpdateReminders(today, ReminderStatus.NOTIFIED, "today");

        } catch (Exception e) {
            context.getLogger().log("Error: " + e.getMessage());
        }

        return null;
    }

    protected void sendAndUpdateReminders(List<Reminder> reminders, ReminderStatus status, String timeLabel) {
        SNS_SERVICE.sendEmail(reminders, timeLabel);
        PERSISTENCE.updateReminderStatus(reminders, status);
    }
}
