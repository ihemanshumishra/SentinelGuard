# Contributing to SentinelGuard

Thank you for your interest in improving SentinelGuard!

## How to Contribute
1. Fork the repository.
2. Create a feature branch (`git checkout -b feat/your-feature`).
3. Make sure your changes compile cleanly with `./gradlew assembleDebug` (or `.\gradlew.bat assembleDebug` on Windows).
4. Keep scans grounded in real Android system APIs — **no mock or placeholder data**.
5. Avoid committing `local.properties`, APKs, signing keys, or API keys.
6. Open a Pull Request describing what you changed and how you tested it on a real device/emulator.

## Reporting Bugs
Please open a GitHub Issue including:
- Android version and device model
- Steps to reproduce
- Relevant logs (please redact personal package names or API keys if needed)

## License
By contributing, you agree that your contributions will be licensed under the [MIT License](LICENSE).
