#!/bin/sh
set -eu
# Run after the pinned backend has been rebuilt with the stable extractor.
source_dir=$1
baseline=$2
output=$3
mkdir -p "$output/classes" "$output/tests"
javac -J-Xmx256m -J-XX:MaxMetaspaceSize=128m -J-XX:ActiveProcessorCount=1 -proc:none --release 21 \
 -cp "$baseline" -d "$output/classes" "$output/StreamInfo.java" \
 "$source_dir/tools/piped-backend-diagnostics/extractor/org/schabi/newpipe/extractor/stream/StreamExtractionDiagnostics.java" \
 "$source_dir/tools/piped-backend-diagnostics/backend/StreamHandlers.java"
javac -J-Xmx128m -J-XX:ActiveProcessorCount=1 -proc:none --release 21 \
 -cp "$output/classes:$baseline" -d "$output/tests" "$source_dir"/tools/piped-backend-diagnostics/test/*.java \
 "$source_dir/tools/piped-backend-extractor-update/ExtractorProbe.java"
java -Xmx128m -XX:ActiveProcessorCount=1 -cp "$output/tests:$output/classes:$baseline" StreamExtractionDiagnosticsTest
java -Xmx128m -XX:ActiveProcessorCount=1 -cp "$output/tests" JarOverlay "$baseline" "$output/piped.jar" "$output/classes"
java -Xmx128m -XX:ActiveProcessorCount=1 -cp "$output/tests:$output/piped.jar" StreamExtractionDiagnosticsTest
