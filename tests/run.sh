#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d "$PWD/.test.XXXXXXXX")"
trap 'rm -rf "$tmp"' EXIT
if command -v javac >/dev/null 2>&1; then
  compiler=(javac)
else
  compiler=(java -m jdk.compiler/com.sun.tools.javac.Main)
fi
"${compiler[@]}" -d "$tmp" app/src/main/java/ru/swipecontrol/Route.java tests/RouteTest.java
java -cp "$tmp" RouteTest
"${compiler[@]}" -d "$tmp" app/src/main/java/ru/swipecontrol/SwipeGesture.java tests/SwipeGestureTest.java
java -cp "$tmp" SwipeGestureTest
"${compiler[@]}" -d "$tmp" app/src/main/java/ru/swipecontrol/{Route,LaunchPolicy}.java tests/LaunchPolicyTest.java
java -cp "$tmp" ru.swipecontrol.LaunchPolicyTest
python3 - <<'PY'
from pathlib import Path
import xml.etree.ElementTree as ET
src=Path("app/src/main")
for p in src.rglob("*.xml"): ET.parse(p)
for p in src.rglob("*.java"):
    assert "AccessibilityService" not in p.read_text(),p
    assert "FLAG_REQUEST_TOUCH_EXPLORATION_MODE" not in p.read_text(),p
manifest=(src/"AndroidManifest.xml").read_text()
assert "BIND_ACCESSIBILITY_SERVICE" not in manifest
panel=(src/"java/ru/swipecontrol/PanelService.java").read_text()
assert "FLAG_NOT_TOUCH_MODAL" in panel and "TYPE_APPLICATION_OVERLAY" in panel
assert "dp(272),dp(64)" in panel
assert "ACTION_SCREEN_ON" in panel and "START_STICKY" in panel
assert "android.uid.system" not in manifest and "MY_PACKAGE_REPLACED" in manifest
launch=(src/"java/ru/swipecontrol/AppLaunch.java").read_text()
assert "setLaunchDisplayId" in launch and "isActivityStartAllowedOnDisplay" in launch
assert "startActivity" in launch
assert "OemBackend" not in panel and "ДЕМО" not in panel
print("PASS: no accessibility registration, bounded nonmodal overlay, Android launch and wake wiring")
PY
