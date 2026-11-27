#!/usr/bin/env bash
#
# Measures Match History (Screen 4) with a long history on a connected phone or emulator: opening
# it from the History tab, flinging the list down and back up, and searching by team. It prints
# frame timing for each, and the memory used.
#
# Measure the release-like "benchmark" build; debug builds of Compose run several times slower.
# SEED_MATCHES=N first fills history with N finished matches (seed_history.py builds Room's file
# on this computer). Only a debuggable app lets a file be copied into its storage, so the debug
# build is installed to copy it in, then the benchmark build is installed over it; Android keeps
# the app's data when an app is updated with the same signature.
#
#   ./gradlew :app:assembleDebug :app:assembleBenchmark
#   SEED_MATCHES=300 scripts/perf/measure_history.sh
#
# Seeding replaces the match history on that device, so it only happens when asked.
set -euo pipefail

PACKAGE="com.gullycricket"
ACTIVITY="$PACKAGE/.MainActivity"
ADB="${ADB:-adb}"
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
DEBUG_APK="${DEBUG_APK:-$ROOT/app/build/outputs/apk/debug/app-debug.apk}"
BENCHMARK_APK="${BENCHMARK_APK:-$ROOT/app/build/outputs/apk/benchmark/app-benchmark.apk}"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
# shellcheck source=ui_helpers.sh
source "$(dirname "$0")/ui_helpers.sh"

echo "Device: $(shell getprop ro.product.model), Android $(shell getprop ro.build.version.release), screen $(screen_size)"
echo

# 1. Optional: fill history ---------------------------------------------------------------------
if [[ -n "${SEED_MATCHES:-}" ]]; then
  python3 -I "$(dirname "$0")/seed_history.py" "$SEED_MATCHES" "$WORK/seed.db"
  "$ADB" install -r "$DEBUG_APK" >/dev/null
  shell am force-stop "$PACKAGE"
  "$ADB" push "$WORK/seed.db" /data/local/tmp/history_seed.db >/dev/null
  shell chmod 644 /data/local/tmp/history_seed.db
  shell "run-as $PACKAGE sh -c 'mkdir -p databases && cp /data/local/tmp/history_seed.db databases/cricket_companion.db && rm -f databases/cricket_companion.db-wal databases/cricket_companion.db-shm'"
  shell rm /data/local/tmp/history_seed.db
  "$ADB" install -r "$BENCHMARK_APK" >/dev/null
  echo "History filled with $SEED_MATCHES matches; benchmark build installed over it."
  echo
fi

size="$(screen_size)"; width="${size%x*}"; height="${size#*x}"
fling() {  # $1: up or down
  if [[ "$1" == down ]]; then
    shell input swipe $((width / 2)) $((height * 7 / 10)) $((width / 2)) $((height * 3 / 10)) 150
  else
    shell input swipe $((width / 2)) $((height * 3 / 10)) $((width / 2)) $((height * 7 / 10)) 150
  fi
}

# 2. Opening History from Setup's tab -----------------------------------------------------------
shell am start -W -S -n "$ACTIVITY" >/dev/null
sleep 2
dump_ui
tab="$(centre_of bottom_tab_history)"
[[ -n "$tab" ]] || { echo "The History tab is not on screen" >&2; exit 1; }
shell dumpsys gfxinfo "$PACKAGE" reset >/dev/null
shell input tap $tab
sleep 3
dump_ui
[[ -n "$(centre_of history_list)" ]] || { echo "History did not open with matches" >&2; exit 1; }
echo "Opening History:"
print_frame_stats
print_main_thread
echo

# 3. Flinging the list down and back up ---------------------------------------------------------
shell dumpsys gfxinfo "$PACKAGE" reset >/dev/null
for _ in 1 2 3 4 5 6 7 8 9 10; do fling down; done
for _ in 1 2 3 4 5 6 7 8 9 10; do fling up; done
sleep 1
echo "Flinging the list (20 flings):"
print_frame_stats
print_main_thread
echo

# 4. Searching by team, a letter at a time ------------------------------------------------------
tap_tag history_search up
sleep 1
shell dumpsys gfxinfo "$PACKAGE" reset >/dev/null
for letter in K i n g s; do shell input text "$letter"; done
sleep 2
echo "Typing \"Kings\" into the search:"
print_frame_stats
print_main_thread
shell input keyevent 4  # close the keyboard
print_memory
