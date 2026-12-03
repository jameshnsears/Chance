#!/usr/bin/env bash

# curl -Os https://cli.codecov.io/latest/linux/codecov
# chmod +x codecov

source ./bin/envvars.sh

# clear; ./gradlew clean jacocoFdroidDebugUnitTestReport
# ./bin/codecov upload-process --disable-search -F unitTest -f app/build/reports/jacoco/unitTest.xml

# adb devices
# emulator -avd 36.0_AOSP
# clear; ./gradlew clean jacocoFdroidDebugAndroidTestReport
# ./bin/codecov upload-process --disable-search -F androidTest -f app/build/reports/jacoco/androidTest.xml
