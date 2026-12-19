#!/usr/bin/env bash
# XiXiの六壬阁 —— 本机一键构建脚本（换电脑后只需改下面几行路径）
# 用法：  ./build-local.sh test    # 跑 39 项单元测试
#        ./build-local.sh release  # 打 release APK（R8 混淆）
#        ./build-local.sh both     # 先测试再打包（默认）
export JAVA_HOME="/d/AndroidDev/jdk-21"
export ANDROID_HOME="/d/AndroidDev/sdk"
export ANDROID_SDK_ROOT="/d/AndroidDev/sdk"
export PATH="$JAVA_HOME/bin:$PATH"
GRADLE="/d/AndroidDev/gradle-9.9.3/bin/gradle.bat"
cd "$(dirname "$0")" || exit 1

ACTION="${1:-both}"
echo "JAVA_HOME=$JAVA_HOME"
echo "java: $("$JAVA_HOME/bin/java.exe" -version 2>&1 | head -1)"
echo "动作: $ACTION"
echo "----------------------------------------"

run_test() {
  echo ">>> 运行单元测试..."
  "$GRADLE" testDebugUnitTest --no-daemon
}
run_release() {
  echo ">>> 构建 release APK..."
  "$GRADLE" assembleRelease --no-daemon
  APK="app/build/outputs/apk/release/app-release.apk"
  if [ -f "$APK" ]; then
    echo ">>> APK 已生成: $APK"
    ls -lh "$APK"
  else
    echo "!!! 未找到 APK，请检查构建日志"
    exit 2
  fi
}

case "$ACTION" in
  test)    run_test ;;
  release) run_release ;;
  both)    run_test && run_release ;;
  *)       echo "用法: $0 {test|release|both}"; exit 1 ;;
esac
