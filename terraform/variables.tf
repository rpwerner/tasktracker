variable "aws_region" {
  description = "AWS region"
  type        = string
  default     = "eu-west-2"
}

variable "sns_email" {
  description = "Email address to receive reminder notifications"
  type        = string
}

variable "jar_path" {
  description = "Path to the fat JAR produced by mvn clean package"
  type        = string
  default     = "../target/tasktracker-1.0-SNAPSHOT.jar"
}

variable "lambda_runtime" {
  description = "Java Lambda runtime"
  type        = string
  default     = "java21"
}

variable "lambda_memory_mb" {
  description = "Lambda memory in MB"
  type        = number
  default     = 512
}

variable "lambda_timeout_seconds" {
  description = "Lambda timeout in seconds"
  type        = number
  default     = 30
}

variable "scheduler_timezone" {
  description = "Timezone for the EventBridge Scheduler"
  type        = string
  default     = "Europe/London"
}
