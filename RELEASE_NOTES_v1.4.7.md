# Distributed Rate Limiter v1.4.7

Released 2026-12-22.

## Security updates

- Upgrade Spring Boot to 4.1.4, Springdoc to 3.2.1, Jackson 2 to 2.23.1 and Jackson 3 to 3.3.1. Use Spring Boot's patched Tomcat and Netty versions.
- Require BusyBox, BusyBox shell and SSL client 1.38.0-r13 or newer in the Alpine 3.25 container.
- Include the dashboard cross-spawn and minimatch security updates merged since v1.4.6. Upgrade Vite to 6.4.6 and semver to 6.3.2 and 7.8.6; npm audit reports zero vulnerabilities.

## Verification

Authenticated Snyk scans of Maven dependencies and the rebuilt container reported zero vulnerabilities. The Maven test suite completed with 557 tests, two skipped and zero failures or errors.

## Upgrade

Use the v1.4.7 JAR or container and retain your existing Redis and application configuration. Java 21 is required.
