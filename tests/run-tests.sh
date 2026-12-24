#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# Runs PadFont's desktop tests: pure-Java FontInspector/FontRepository tests + font.sh dry runs.
set -eu

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"
JAVAC=${JAVAC:-javac}
JAVA=${JAVA:-java}

echo "== Compiling pure-Java core =="
rm -rf build/test-classes
mkdir -p build/test-classes
"$JAVAC" -encoding UTF-8 --release 8 -d build/test-classes \
  src/dev/warage/padfont/Lang.java \
  src/dev/warage/padfont/Guide.java \
  src/dev/warage/padfont/FontInspector.java \
  src/dev/warage/padfont/RootRunner.java \
  src/dev/warage/padfont/FontRepository.java \
  src/dev/warage/padfont/Readiness.java \
  src/dev/warage/padfont/IconChoice.java \
  tests/dev/warage/padfont/FontInspectorTest.java \
  tests/dev/warage/padfont/LangTest.java \
  tests/dev/warage/padfont/GuideTest.java

echo "== Running JVM unit tests =="
"$JAVA" -cp build/test-classes dev.warage.padfont.FontInspectorTest
"$JAVA" -cp build/test-classes dev.warage.padfont.LangTest
"$JAVA" -cp build/test-classes dev.warage.padfont.GuideTest

echo "== Running font.sh tests =="
sh tests/font-sh-test.sh

echo "== Running CI helper tests =="
sh tests/ci-test.sh

echo ""
echo "ALL TESTS PASSED"
