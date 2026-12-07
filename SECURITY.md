# Security Policy

This project handles tax and business data, so security reports are taken seriously.

## Supported versions

The project is under active development and not production-ready. Only the `main` branch receives fixes.

## Reporting a vulnerability

Please **do not open a public issue** for security problems.
Use GitHub's private vulnerability reporting: *Security tab > Report a vulnerability*.

Include: affected component, steps to reproduce, impact, and any suggested fix.
I will acknowledge reports as soon as I can and credit reporters who wish to be named.

## Out of scope / reminders

- Never share real certificates (.p12), passwords, tokens or taxpayer data in reports.
- The SRI integration is disabled by default (`SRI_NETWORK_ENABLED=false`).
