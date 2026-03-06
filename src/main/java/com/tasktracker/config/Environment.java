package com.tasktracker.config;

public class Environment {

    public static final String TABLE_NAME =
            System.getenv("DYNAMODB_TABLE_NAME");

    public static final String SNS_TOPIC_ARN =
            System.getenv("SNS_TOPIC_ARN");

    public static final String GSI_NAME =
            System.getenv("GSI_NAME");
}