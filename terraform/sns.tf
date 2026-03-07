resource "aws_sns_topic" "alerts" {
  name = "tasktracker-alerts"

  tags = {
    Project = local.project
  }
}

resource "aws_sns_topic_subscription" "email" {
  topic_arn = aws_sns_topic.alerts.arn
  protocol  = "email"
  endpoint  = var.sns_email
}
