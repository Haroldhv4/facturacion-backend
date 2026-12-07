Contributing / Contribuir

Thanks for your interest! Contributions in English or Spanish are welcome. ¡Gracias por tu interés! Se aceptan contribuciones en español o inglés.

Ground rules
Open an issue before large changes so we can agree on the approach.
Never commit secrets, certificates (.p12), passwords, tokens or real taxpayer data.
Do not rewrite already-applied Flyway migrations; add a new one.
Hibernate stays on ddl-auto=validate; schema changes go through Flyway.
Keep changes focused: one concern per pull request.
Development setup

Requirements: Git, JDK 25, Docker (Linux containers).

bash
./mvnw clean test verify      # Linux/macOS
.\mvnw.cmd clean test verify  # Windows

Tests use Testcontainers with a disposable PostgreSQL; Docker is required. Coverage report: target/site/jacoco/index.html.

Pull requests
Fork and create a branch from main.
Add or update tests for your change.
Make sure clean test verify passes.
Describe what changed and why; link the related issue.
Good first issues

Look for the good first issue and help wanted labels: documentation, tests, API examples, translations, and small bug fixes.

Conduct

Be respectful and constructive. Harassment or abusive behavior is not tolerated.
