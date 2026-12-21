# Security Policy

## Privacy Guarantee
- All app, certificate, permission, and file scans execute locally on your device.
- `android:allowBackup="false"` is enabled to prevent sensitive local data (such as an optional VirusTotal API key) from leaking into unencrypted backups.
- The optional VirusTotal API v3 key is stored via `EncryptedSharedPreferences`.

## Reporting a Vulnerability
If you discover a security issue in SentinelGuard, please do **not** open a public issue with exploit details. Instead, contact the maintainer **[@ihemanshumishra](https://github.com/ihemanshumishra)** privately or use GitHub's private Security Advisory feature once enabled on the repository.
