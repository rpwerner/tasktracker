package com.tasktracker.service;

import com.tasktracker.config.AwsClients;
import com.tasktracker.config.Environment;
import com.tasktracker.model.Reminder;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import java.util.List;

public class SNSService {

    public void sendEmail(List<Reminder> reminders, String timeLabel) {
        try {
            if(!reminders.isEmpty()) {
                AwsClients.sns().publish(PublishRequest.builder()
                        .topicArn(Environment.SNS_TOPIC_ARN)
                        .subject("TaskTracker Reminder")
                        .message(buildMessage(reminders, timeLabel))
                        .build());
                System.out.println("Email sent for "+ reminders.size() + " reminders");

            }
        } catch (Exception e) {
            System.out.println("Email failed: " + e.getMessage());
        }
    }

    protected String buildMessage(List<Reminder> reminders, String timeLabel) {
        StringBuilder message = new StringBuilder();
        message.append("Hi! \nYou have the following reminders for ");
        message.append(timeLabel+": \n");
        reminders.forEach(r -> message.append(
                String.format(""" 
                        %s (%s) 
                    """, r.title(), r.reminderDate()))
        );
        return message.toString();
    }

}
