# Contributing to Droid Maid

Thank you for your interest in contributing to **Droid Maid**! We welcome community contributions that uphold our core values: free software, user privacy, and rock-solid code quality.

## Development Setup

1. **Prerequisites**:
   - JDK 17 (e.g. Eclipse Temurin 17)
   - Android SDK with API 36 platform and Build Tools 36.0.0
   - Gradle 8.9 (via included `./gradlew`)

2. **Clone & Build**:
   ```bash
   git clone https://github.com/freedroid/droid-maid.git
   cd droid-maid
   ./gradlew test
   ./gradlew assembleDebug
   ```

3. **Code Style & Architecture Guidelines**:
   - MVVM architecture with Kotlin Coroutines and StateFlow.
   - Jetpack Compose with Material 3 theming.
   - Offload all disk I/O and hash computations to `Dispatchers.IO`.
   - Never load large file contents into memory; always use streaming buffers (≤ 32 KB).
   - Never bypass Android security boundaries or delete personal user files without explicit confirmation.

## Testing Guidelines

Always run the test suite before submitting a pull request:
```bash
./gradlew test
```

## Submitting Pull Requests

1. Fork the repository and create a feature branch (`feature/your-feature-name`).
2. Commit clear, atomic changes.
3. Verify compilation and test suite passes.
4. Submit a Pull Request describing your changes and benefits.
