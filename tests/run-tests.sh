#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# Runs PadFont's desktop tests: pure-Java core (FontInspector/FontRepository/Lang/Guide/AppUpdater/Tabs/
# GlassLevel/ThemeMode/InstallCheck) + font.sh dry runs + CI helper checks.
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
  src/dev/warage/padfont/Diagnostics.java \
  src/dev/warage/padfont/UiTokens.java \
  src/dev/warage/padfont/HeroFit.java \
  src/dev/warage/padfont/ScrollAnchor.java \
  src/dev/warage/padfont/Guide.java \
  src/dev/warage/padfont/FontInspector.java \
  src/dev/warage/padfont/RootRunner.java \
  src/dev/warage/padfont/FontRepository.java \
  src/dev/warage/padfont/Readiness.java \
  src/dev/warage/padfont/IconChoice.java \
  src/dev/warage/padfont/Tabs.java \
  src/dev/warage/padfont/GlassLevel.java \
  src/dev/warage/padfont/PreviewSize.java \
  src/dev/warage/padfont/GlassSliderGesture.java \
  src/dev/warage/padfont/ThemeMode.java \
  src/dev/warage/padfont/InstallCheck.java \
  src/dev/warage/padfont/AppUpdater.java \
  src/dev/warage/padfont/UpdateCheck.java \
  src/dev/warage/padfont/UpdateProgress.java \
  src/dev/warage/padfont/DownloadHistory.java \
  src/dev/warage/padfont/UpdateHistory.java \
  src/dev/warage/padfont/UpdateStorage.java \
  src/dev/warage/padfont/AccordionPrefs.java \
  src/dev/warage/padfont/PrefsBackup.java \
  src/dev/warage/padfont/NarrowLayout.java \
  src/dev/warage/padfont/SingleFlight.java \
  src/dev/warage/padfont/CompareSample.java \
  src/dev/warage/padfont/PickedCache.java \
  src/dev/warage/padfont/UiSpec.java \
  src/dev/warage/padfont/LiquidGlassTabBarModel.java \
  src/dev/warage/padfont/Spring.java \
  src/dev/warage/padfont/TabBarMath.java \
  src/dev/warage/padfont/GlyphClass.java \
  tests/dev/warage/padfont/FontInspectorTest.java \
  tests/dev/warage/padfont/LangTest.java \
  tests/dev/warage/padfont/GuideTest.java \
  tests/dev/warage/padfont/AppUpdaterTest.java \
  tests/dev/warage/padfont/UiModelTest.java \
  tests/dev/warage/padfont/SliderTouchTest.java \
  tests/dev/warage/padfont/CompareTest.java \
  tests/dev/warage/padfont/PrefsBackupTest.java

echo "== Running JVM unit tests =="
"$JAVA" -cp build/test-classes dev.warage.padfont.FontInspectorTest
"$JAVA" -cp build/test-classes dev.warage.padfont.LangTest
"$JAVA" -cp build/test-classes dev.warage.padfont.GuideTest
"$JAVA" -cp build/test-classes dev.warage.padfont.AppUpdaterTest
"$JAVA" -cp build/test-classes dev.warage.padfont.UiModelTest
"$JAVA" -cp build/test-classes dev.warage.padfont.SliderTouchTest
"$JAVA" -cp build/test-classes dev.warage.padfont.CompareTest
"$JAVA" -cp build/test-classes dev.warage.padfont.PrefsBackupTest

echo "== Running font.sh tests =="
sh tests/font-sh-test.sh

echo "== Running CI helper tests =="
sh tests/ci-test.sh

echo ""
echo "ALL TESTS PASSED"
