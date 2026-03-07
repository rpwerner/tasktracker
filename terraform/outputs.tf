output "api_endpoint" {
  description = "POST /reminders endpoint URL"
  value       = "${aws_api_gateway_stage.prod.invoke_url}/reminders"
}

output "dynamodb_table_name" {
  description = "DynamoDB table name"
  value       = aws_dynamodb_table.reminders.name
}

output "sns_topic_arn" {
  description = "SNS topic ARN"
  value       = aws_sns_topic.alerts.arn
}

output "create_reminder_lambda_arn" {
  description = "CreateReminderHandler Lambda ARN"
  value       = aws_lambda_function.create_reminder.arn
}

output "send_reminder_lambda_arn" {
  description = "SendReminderHandler Lambda ARN"
  value       = aws_lambda_function.send_reminder.arn
}
