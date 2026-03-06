package com.tasktracker.config;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.sns.SnsClient;

public class AwsClients {

    private static final DynamoDbClient DYNAMO = DynamoDbClient
            .builder()
            .region(Region.EU_WEST_2)
            .build();

    private static final SnsClient SNS = SnsClient
            .builder()
            .region(Region.EU_WEST_2)
            .build();

    public static DynamoDbClient dynamoDb() {
        return DYNAMO;
    }

    public static SnsClient sns() {
        return SNS;
    }
}