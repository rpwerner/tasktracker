resource "aws_dynamodb_table" "reminders" {
  name         = local.table_name
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "id"

  attribute {
    name = "id"
    type = "S"
  }

  attribute {
    name = "reminderStatus"
    type = "S"
  }

  attribute {
    name = "reminderDate"
    type = "S"
  }

  global_secondary_index {
    name            = local.gsi_name
    hash_key        = "reminderStatus"
    range_key       = "reminderDate"
    projection_type = "ALL"
  }

  tags = {
    Project = local.project
  }
}
