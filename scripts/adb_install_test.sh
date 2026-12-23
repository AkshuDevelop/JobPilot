#!/bin/bash
# JobPilot ADB Install & Smoke Test Script
# Usage: ./scripts/adb_install_test.sh

set -e

echo "========================================="
echo "JobPilot ADB Install & Smoke Test"
echo "========================================="

# Check for connected device
echo "Checking for connected device..."
if ! adb devices | grep -q "device$"; then
    echo "ERROR: No device connected. Please connect a device via USB or wireless ADB."
    echo "Wireless ADB: adb tcpip 5555 && adb connect <device-ip>:5555"
    exit 1
fi

DEVICE=$(adb devices | grep "device$" | head -1 | cut -f1)
echo "Found device: $DEVICE"

# Build debug APK
echo ""
echo "Building debug APK..."
./gradlew assembleDebug

if [ ! -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
    echo "ERROR: APK not found after build"
    exit 1
fi

APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
echo "APK built: $APK_PATH"

# Install APK
echo ""
echo "Installing APK..."
adb install -r "$APK_PATH"

if [ $? -ne 0 ]; then
    echo "ERROR: APK installation failed"
    exit 1
fi

echo "APK installed successfully"

# Launch MainActivity
echo ""
echo "Launching MainActivity..."
adb shell am start -n com.jobpilot/.MainActivity

# Wait for app to start
echo "Waiting for app to initialize..."
sleep 3

# Check for crashes in logcat
echo ""
echo "Checking for crashes..."
CRASH_LOGS=$(adb logcat -d -t 100 | grep -iE "(crash|exception|fatal|error.*jobpilot)" || true)

if [ -n "$CRASH_LOGS" ]; then
    echo "CRASH DETECTED!"
    echo "$CRASH_LOGS"
    exit 1
else
    echo "SMOKE TEST PASSED - No crashes on launch"
fi

# Navigate through all 4 tabs
echo ""
echo "Navigating through all 4 tabs..."

# Get screen dimensions for tap coordinates
SCREEN_WIDTH=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | cut -d'x' -f1)
SCREEN_HEIGHT=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | cut -d'x' -f2)

echo "Screen size: ${SCREEN_WIDTH}x${SCREEN_HEIGHT}"

# Calculate tab positions (bottom bar area)
# Assuming 4 tabs evenly distributed at bottom
TAB_Y=$((SCREEN_HEIGHT - 100))
TAB_WIDTH=$((SCREEN_WIDTH / 4))

TAB1_X=$((TAB_WIDTH / 2))           # Home - center of first quarter
TAB2_X=$((TAB_WIDTH + TAB_WIDTH / 2))   # Applications - center of second quarter
TAB3_X=$((2 * TAB_WIDTH + TAB_WIDTH / 2)) # Referrals - center of third quarter
TAB4_X=$((3 * TAB_WIDTH + TAB_WIDTH / 2)) # Profile - center of fourth quarter

echo "Tab coordinates: Home($TAB1_X,$TAB_Y) Applications($TAB2_X,$TAB_Y) Referrals($TAB3_X,$TAB_Y) Profile($TAB4_X,$TAB_Y)"

# Navigate to each tab
echo "Tapping Home tab..."
adb shell input tap $TAB1_X $TAB_Y
sleep 1

echo "Tapping Applications tab..."
adb shell input tap $TAB2_X $TAB_Y
sleep 1

echo "Tapping Referrals tab..."
adb shell input tap $TAB3_X $TAB_Y
sleep 1

echo "Tapping Profile tab..."
adb shell input tap $TAB4_X $TAB_Y
sleep 1

# Final crash check
echo ""
echo "Final crash check after tab navigation..."
CRASH_LOGS=$(adb logcat -d -t 50 | grep -iE "(crash|exception|fatal)" || true)

if [ -n "$CRASH_LOGS" ]; then
    echo "CRASH DETECTED during tab navigation!"
    echo "$CRASH_LOGS"
    exit 1
else
    echo "ALL TABS NAVIGATED CRASH-FREE"
fi

echo ""
echo "========================================="
echo "ALL TESTS PASSED!"
echo "========================================="
echo "JobPilot installed and verified crash-free across all 4 tabs."
echo ""
echo "Next steps:"
echo "  1. Open the app on your device"
echo "  2. Go to Profile → API Keys to add your Gemini/Serper keys"
echo "  3. Go to Profile → Gmail to connect your Gmail account"
echo "  4. Go to Home → Tap Scan to discover jobs"
echo "========================================="