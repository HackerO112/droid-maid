# Security Policy — Droid Maid

## Supported Versions

| Version | Supported          |
| ------- | ------------------ |
| 0.1.x   | :white_check_mark: |

## Reporting a Vulnerability

If you discover a security vulnerability or accidental file handling bug in Droid Maid:
1. Do not open a public issue.
2. Email details to `security@freedroid.org` or report via GitHub Private Vulnerability Reporting.
3. Include clear steps to reproduce the issue, affected Android version, and device model.
4. We aim to acknowledge reports within 48 hours and provide patches promptly.

## Security Practices in Droid Maid

- **No Network Permission**: Droid Maid does not declare `android.permission.INTERNET`, providing a strong sandbox guarantee against exfiltration.
- **Double Confirmation on Deletions**: Deletion flows require explicit user confirmation displaying item counts and byte amounts.
- **Strict Intent Routing**: Uses explicit intents and standard Android Settings / Uninstall dialogs to avoid privilege escalation.
- **Safe FileProvider**: Reports and exports are shared strictly via sandboxed `androidx.core.content.FileProvider`.
