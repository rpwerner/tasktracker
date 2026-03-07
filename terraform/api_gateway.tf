# ── REST API ───────────────────────────────────────────────────────────────────

resource "aws_api_gateway_rest_api" "tasktracker" {
  name = "tasktracker-api"

  endpoint_configuration {
    types = ["REGIONAL"]
  }

  tags = {
    Project = local.project
  }
}

# ── /reminders resource ────────────────────────────────────────────────────────

resource "aws_api_gateway_resource" "reminders" {
  rest_api_id = aws_api_gateway_rest_api.tasktracker.id
  parent_id   = aws_api_gateway_rest_api.tasktracker.root_resource_id
  path_part   = "reminders"
}

# ── POST method ────────────────────────────────────────────────────────────────

resource "aws_api_gateway_method" "post_reminders" {
  rest_api_id   = aws_api_gateway_rest_api.tasktracker.id
  resource_id   = aws_api_gateway_resource.reminders.id
  http_method   = "POST"
  authorization = "NONE"
}

# ── Lambda proxy integration ───────────────────────────────────────────────────

resource "aws_api_gateway_integration" "post_reminders" {
  rest_api_id             = aws_api_gateway_rest_api.tasktracker.id
  resource_id             = aws_api_gateway_resource.reminders.id
  http_method             = aws_api_gateway_method.post_reminders.http_method
  integration_http_method = "POST"
  type                    = "AWS_PROXY"
  uri                     = aws_lambda_function.create_reminder.invoke_arn
}

# ── Deployment ─────────────────────────────────────────────────────────────────

resource "aws_api_gateway_deployment" "prod" {
  rest_api_id = aws_api_gateway_rest_api.tasktracker.id

  # Force redeploy when the integration or method changes
  triggers = {
    redeployment = sha1(jsonencode([
      aws_api_gateway_resource.reminders,
      aws_api_gateway_method.post_reminders,
      aws_api_gateway_integration.post_reminders,
    ]))
  }

  lifecycle {
    create_before_destroy = true
  }

  depends_on = [aws_api_gateway_integration.post_reminders]
}

# ── prod stage ─────────────────────────────────────────────────────────────────

resource "aws_api_gateway_stage" "prod" {
  rest_api_id   = aws_api_gateway_rest_api.tasktracker.id
  deployment_id = aws_api_gateway_deployment.prod.id
  stage_name    = "prod"

  tags = {
    Project = local.project
  }
}
