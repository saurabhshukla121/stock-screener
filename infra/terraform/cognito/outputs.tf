output "user_pool_id" {
  value = aws_cognito_user_pool.main.id
}

output "app_client_id" {
  value = aws_cognito_user_pool_client.web.id
}

output "client_secret_arn" {
  value = aws_secretsmanager_secret.cognito_client.arn
}

output "api_iam_policy_json" {
  value = data.aws_iam_policy_document.api_cognito.json
}
