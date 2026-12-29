variable "environment" {
  description = "Environment name. Use separate Terraform state for development and production."
  type        = string

  validation {
    condition     = contains(["development", "production"], var.environment)
    error_message = "environment must be development or production"
  }
}

variable "aws_region" {
  description = "AWS region for the Cognito user pool. Development and production use ap-south-1."
  type        = string
  default     = "ap-south-1"
}

variable "ses_source_arn" {
  description = "Optional verified SES identity ARN. Leave null to use Cognito email delivery during development."
  type        = string
  default     = null
  nullable    = true
}

variable "ses_from_address" {
  description = "From address used with ses_source_arn."
  type        = string
  default     = null
  nullable    = true
}
