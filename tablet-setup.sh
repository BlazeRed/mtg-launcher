#!/usr/bin/env bash
# One-time kiosk settings on the connected tablet (adb). Safe to run again.
# Undo: Settings app, or the same keys with the old values (printed before each change).
set -euo pipefail

put() { # namespace key value
    echo "$1 $2: $(adb shell settings get "$1" "$2" | tr -d '\r') -> $3"
    adb shell settings put "$1" "$2" "$3"
}

put global stay_on_while_plugged_in 3      # screen on while on AC or USB
put system accelerometer_rotation 0        # rotation locked...
put system user_rotation 1                 # ...in landscape
put global heads_up_notifications_enabled 0 # no notification pop-ups over the game
