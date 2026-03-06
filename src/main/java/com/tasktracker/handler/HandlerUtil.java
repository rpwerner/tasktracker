package com.tasktracker.handler;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;

public class HandlerUtil {
    public static APIGatewayProxyResponseEvent response(int statusCode, String body) {
        return new APIGatewayProxyResponseEvent()
                .withStatusCode(statusCode)
                .withBody(body);
    }
}
