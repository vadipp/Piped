# Failure diagnostics overlay

This overlay targets backend revision `6d0ad06` and its pinned NewPipeExtractor
revision `c83884eb5d2e9f077348acec3a2d9e9dc920ae91`. The extractor's StreamInfo
source is retained under its original GPL license. Its only change calls
StreamExtractionDiagnostics when no combined video or audio streams are found.

The diagnostic exception contains stream/error counts and bounded sanitized
snapshots of captured errors. Nested exception types, code stack frames, extraction
stage and recognized HTTP/restriction/timeout/parsing categories are preserved.
Arbitrary upstream messages and response bodies are never retained. Unknown
messages are explicitly marked withheld. Errors can occur with an empty captured
error list; counts expose that limitation without inventing a reason.

The backend handler adds a failure-only video ID, elapsed time and exception type.
No retries, extraction choices, API schema, credentials or other dependencies change.

`build.sh` compiles against the exact deployed fat JAR using Java21 and replaces
only StreamInfo (including its nested exception), the new helper and StreamHandlers.
It runs the diagnostic tests both against compiled classes and the resulting JAR.
This preserves all existing runtime dependencies and native libraries. Supply the
source read-only at `/source`, the original JAR at `/baseline/piped.jar` and a
writable `/output` in an isolated resource-bounded worker. Record the baseline
image/JAR and output hashes for each rollout. A different baseline requires a new
source compatibility review; do not silently reuse the overlay on newer versions.
The build script rejects any baseline JAR whose SHA256 differs from the reviewed
one. The supplied Dockerfile pins the corresponding public runtime image.

Package the output JAR in an image derived from the exact baseline image and retain
its entrypoint, health check and application configuration. Rollback selects the
previous image. Tests use synthetic identifiers and secrets only.
