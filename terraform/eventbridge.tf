resource "aws_scheduler_schedule" "daily_reminder" {
  name       = "tasktracker-daily-reminder"
  group_name = "default"

  flexible_time_window {
    mode = "OFF"
  }

  schedule_expression          = "cron(0 7 * * ? *)"
  schedule_expression_timezone = var.scheduler_timezone

  target {
    arn      = aws_lambda_function.send_reminder.arn
    role_arn = aws_iam_role.scheduler.arn

    retry_policy {
      maximum_retry_attempts = 2
    }
  }
}
