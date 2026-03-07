# ── CloudWatch log groups ──────────────────────────────────────────────────────

resource "aws_cloudwatch_log_group" "create_reminder" {
  name              = "/aws/lambda/tasktracker-create-reminder"
  retention_in_days = 14

  tags = {
    Project = local.project
  }
}

resource "aws_cloudwatch_log_group" "send_reminder" {
  name              = "/aws/lambda/tasktracker-send-reminder"
  retention_in_days = 14

  tags = {
    Project = local.project
  }
}

# ── Lambda: CreateReminderHandler ─────────────────────────────────────────────

resource "aws_lambda_function" "create_reminder" {
  function_name = "tasktracker-create-reminder"
  role          = aws_iam_role.lambda.arn
  runtime       = var.lambda_runtime
  handler       = "com.tasktracker.handler.CreateReminderHandler::handleRequest"

  filename         = var.jar_path
  source_code_hash = filebase64sha256(var.jar_path)

  memory_size = var.lambda_memory_mb
  timeout     = var.lambda_timeout_seconds

  environment {
    variables = {
      DYNAMODB_TABLE_NAME = local.table_name
      GSI_NAME            = local.gsi_name
    }
  }

  depends_on = [
    aws_iam_role_policy_attachment.lambda_basic_execution,
    aws_cloudwatch_log_group.create_reminder,
  ]

  tags = {
    Project = local.project
  }
}

# ── Lambda: SendReminderHandler ───────────────────────────────────────────────

resource "aws_lambda_function" "send_reminder" {
  function_name = "tasktracker-send-reminder"
  role          = aws_iam_role.lambda.arn
  runtime       = var.lambda_runtime
  handler       = "com.tasktracker.handler.SendReminderHandler::handleRequest"

  filename         = var.jar_path
  source_code_hash = filebase64sha256(var.jar_path)

  memory_size = var.lambda_memory_mb
  timeout     = var.lambda_timeout_seconds

  environment {
    variables = {
      DYNAMODB_TABLE_NAME = local.table_name
      GSI_NAME            = local.gsi_name
      SNS_TOPIC_ARN       = aws_sns_topic.alerts.arn
    }
  }

  depends_on = [
    aws_iam_role_policy_attachment.lambda_basic_execution,
    aws_cloudwatch_log_group.send_reminder,
  ]

  tags = {
    Project = local.project
  }
}

# ── API Gateway permission to invoke CreateReminderHandler ────────────────────

resource "aws_lambda_permission" "api_gateway_invoke" {
  statement_id  = "AllowAPIGatewayInvoke"
  action        = "lambda:InvokeFunction"
  function_name = aws_lambda_function.create_reminder.function_name
  principal     = "apigateway.amazonaws.com"
  source_arn    = "${aws_api_gateway_rest_api.tasktracker.execution_arn}/*/*"
}
