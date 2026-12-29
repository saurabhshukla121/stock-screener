locals {
  name                  = "stock-screener-${var.environment}"
  production            = var.environment == "production"
  use_developer_email   = var.ses_source_arn != null
}

resource "aws_cognito_user_pool" "main" {
  name                = local.name
  user_pool_tier      = "ESSENTIALS"
  deletion_protection = local.production ? "ACTIVE" : "INACTIVE"

  username_attributes      = ["email"]
  auto_verified_attributes = ["email"]

  username_configuration {
    case_sensitive = false
  }

  password_policy {
    minimum_length                   = 12
    require_lowercase                = true
    require_numbers                  = true
    require_symbols                  = true
    require_uppercase                = true
    temporary_password_validity_days = 1
  }

  mfa_configuration = "OPTIONAL"

  software_token_mfa_configuration {
    enabled = true
  }

  account_recovery_setting {
    recovery_mechanism {
      name     = "verified_email"
      priority = 1
    }
  }

  admin_create_user_config {
    allow_admin_create_user_only = false
  }

  user_attribute_update_settings {
    attributes_require_verification_before_update = ["email"]
  }

  verification_message_template {
    default_email_option = "CONFIRM_WITH_CODE"
    email_subject        = "Your Northstar verification code"
    email_message        = "Your Northstar verification code is {####}. It expires shortly. If you did not request it, you can ignore this email."
  }

  dynamic "email_configuration" {
    for_each = local.use_developer_email ? [1] : []
    content {
      email_sending_account  = "DEVELOPER"
      source_arn             = var.ses_source_arn
      from_email_address     = var.ses_from_address
    }
  }
}

resource "aws_cognito_user_pool_client" "web" {
  name         = "${local.name}-server-client"
  user_pool_id = aws_cognito_user_pool.main.id

  generate_secret                      = true
  prevent_user_existence_errors        = "ENABLED"
  enable_token_revocation              = true
  auth_session_validity                = 3
  access_token_validity                = 60
  id_token_validity                    = 60
  refresh_token_validity               = 7
  explicit_auth_flows                  = ["ALLOW_ADMIN_USER_PASSWORD_AUTH", "ALLOW_REFRESH_TOKEN_AUTH"]

  token_validity_units {
    access_token  = "minutes"
    id_token      = "minutes"
    refresh_token = "days"
  }
}

resource "aws_secretsmanager_secret" "cognito_client" {
  name                    = "${local.name}/cognito/server-client"
  recovery_window_in_days = local.production ? 30 : 7
}

resource "aws_secretsmanager_secret_version" "cognito_client" {
  secret_id = aws_secretsmanager_secret.cognito_client.id
  secret_string = jsonencode({
    COGNITO_USER_POOL_ID      = aws_cognito_user_pool.main.id
    COGNITO_APP_CLIENT_ID     = aws_cognito_user_pool_client.web.id
    COGNITO_APP_CLIENT_SECRET = aws_cognito_user_pool_client.web.client_secret
    AWS_REGION                = var.aws_region
  })
}

data "aws_iam_policy_document" "api_cognito" {
  statement {
    sid = "AuthenticateUsers"
    actions = [
      "cognito-idp:AdminInitiateAuth",
      "cognito-idp:AdminRespondToAuthChallenge"
    ]
    resources = [aws_cognito_user_pool.main.arn]
  }

  statement {
    sid       = "ReadCognitoClientSecret"
    actions   = ["secretsmanager:GetSecretValue"]
    resources = [aws_secretsmanager_secret.cognito_client.arn]
  }
}
