#!/bin/sh
set -eu
# Run inside a resource-bounded Java 21 JDK worker; baseline is the deployed fat JAR.
echo 'f3631a7bc9a668746c72de1c09abb45bb38097e53062ba2c8f84e7b180050ddf  /baseline/piped.jar' | sha256sum -c -
mkdir -p /output/classes /output/tests
javac -J-Xmx256m -J-XX:MaxMetaspaceSize=128m -J-XX:ActiveProcessorCount=1 \
  -proc:none --release 21 -cp /baseline/piped.jar -d /output/classes \
  /source/extractor/org/schabi/newpipe/extractor/stream/*.java \
  /source/backend/StreamHandlers.java
javac -J-Xmx128m -J-XX:ActiveProcessorCount=1 -proc:none --release 21 \
  -cp /output/classes:/baseline/piped.jar -d /output/tests \
  /source/test/*.java
java -Xmx128m -XX:ActiveProcessorCount=1 -cp /output/tests:/output/classes:/baseline/piped.jar \
  StreamExtractionDiagnosticsTest
java -Xmx128m -XX:ActiveProcessorCount=1 -cp /output/tests JarOverlay \
  /baseline/piped.jar /output/piped.jar /output/classes
java -Xmx128m -XX:ActiveProcessorCount=1 -cp /output/tests:/output/piped.jar \
  StreamExtractionDiagnosticsTest
sha256sum /baseline/piped.jar /output/piped.jar
cat /sys/fs/cgroup/memory.events
if [ -r /sys/fs/cgroup/memory.peak ]; then cat /sys/fs/cgroup/memory.peak; fi
