# Stable backend extractor update

Rebuilds pinned Piped-Backend `6d0ad0698947ad3b4da72ec89d277c2f9a8ec187` with
TeamNewPipe's stable `v0.27.1` (source `6ce85c1af05bbb854bae73f8936fd9f75bb8f9e1`).
The dependency switch also selects matching nanojson and extractor runtime dependencies.

The compatibility changes remove retired client-provider methods and use the
Description record accessor. `prepare.cjs` fails on unexpected source context.
The existing bounded, sanitized failure diagnostics are recompiled against the
new library and verified before and after the JAR overlay. No old StreamInfo
implementation is copied over the updated library.

The runtime derives from the existing pinned backend image, retaining its Java,
entrypoint and health check. `ExtractorProbe` initializes the real downloader and
optional token provider without starting the server, database or background jobs.
Supply video IDs as arguments inside an isolated, resource-bounded worker. It
prints counts and exception types, never media URLs, tokens or arbitrary errors.
Production configuration, credentials and live sample IDs do not belong here.
