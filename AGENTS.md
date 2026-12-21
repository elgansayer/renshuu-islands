# AGENTS.md

## Verification gate

Run `.factory/verify.sh` from the repository root before finishing any change.
It must exit zero and end with `FACTORY VERIFY PASS`; a change must leave it
green. The script writes nothing into the checkout (the website build runs in
a temporary copy).

What it checks, offline:

1. `SHA256SUMS`: every tracked file it lists matches its recorded hash.
2. Web tests: `node --test tests/*.mjs` inside `web/` (the README command).
3. Web build: `node build.mjs` in a temporary copy of `web/`.
4. Android tooling: Python syntax check of `android/tools/*.py` via `ast.parse`.

What it deliberately skips on a host without the toolchain:

- Gradle checks (`make test`, `make build`, `make test-device`) need
  `ANDROID_HOME` and JDK 21; this host has no Android SDK and runs JDK 25.
- `make test-publish` needs `uv` and downloaded `google-auth`, `requests` and
  `cryptography` packages.
- Never run `node extract.mjs` as a check: it rewrites tracked `data/`.

If you change a file covered by `SHA256SUMS`, update its checksum line there
and make sure the gate stays green.
