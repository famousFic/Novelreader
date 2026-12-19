#!/bin/bash
# 一键出 apk（需 JDK + 能联网下载 Gradle/AGP）
set -e
cd "$(dirname "$0")"
if [ ! -f gradle/wrapper/gradle-wrapper.jar ]; then
  echo ">> 缺少 gradle-wrapper.jar，用本地 gradle 生成一次"
  gradle wrapper --gradle-version 7.5 || true
fi
./gradlew assembleDebug
echo ">> APK: app/build/outputs/apk/debug/app-debug.apk"
