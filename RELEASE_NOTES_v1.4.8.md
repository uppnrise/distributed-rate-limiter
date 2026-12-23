# Distributed Rate Limiter v1.4.8

Released 2026-12-23.

## Container security

- Publish a dedicated Alpine 3.25.1 Java 21 runtime image with BusyBox, BusyBox shell and SSL client upgraded to at least 1.38.0-r13.
- Reference the published runtime by its immutable multi-platform digest. Snyk's Dockerfile-based scan can now evaluate the patched base itself, covering CVE-2026-124747, CVE-2025-60876, CVE-2026-38753 and CVE-2026-38755.
- Retain non-root execution and the container health check.

## Upgrade

Use the v1.4.8 JAR or Docker image with your existing Redis and application configuration. Java 21 is required.
