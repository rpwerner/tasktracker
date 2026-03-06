package com.tasktracker.service;

import com.tasktracker.model.Reminder;
import com.tasktracker.model.ReminderStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SNSServiceTest {

    SNSService service = new SNSService();

    @Test
    public void buildMessageWith2Reminders() {
        List<Reminder> list = new ArrayList<>();
        list.add(new Reminder(null, "Title", LocalDate.now(), ReminderStatus.CREATED.toString(), LocalDateTime.now()));
        list.add(new Reminder(null, "Title 2", LocalDate.now(), ReminderStatus.CREATED.toString(), LocalDateTime.now()));
        System.out.println(service.buildMessage(list, "tomorrow"));
    }
}
