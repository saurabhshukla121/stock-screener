# Cognito environments

This module creates one Cognito user pool, one confidential server app client and one Secrets Manager value. Development and production must use separate Terraform state and separate AWS accounts where available.

Both environments are pinned to `ap-south-1` (Mumbai). The module default and checked-in example variable files record that decision.

The checked-in `*.tfvars.example` files are examples only. Do not commit real account identifiers, client secrets, state or environment-specific variable files.

## Development

```powershell
terraform init
terraform workspace new development
terraform plan -var-file development.tfvars
terraform apply -var-file development.tfvars
```

Use an explicit remote-state backend before applying production. Production deletion protection is enabled automatically.

The app client is confidential and supports only server-side username/password authentication and refresh. Cognito MFA is `OPTIONAL`, with TOTP as the only enabled second factor. SMS is intentionally disabled.
