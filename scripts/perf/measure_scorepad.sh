#!/usr/bin/env bash
#
# Measures the Live Scorepad (Screen 2) on a connected phone or emulator, the way an umpire uses
# it: starts a 4-over match from Setup, picks the openers and bowler, then scores two full overs
# as fast as taps can be sent (runs, a wide, a no ball, byes, a wicket with its pickers, Undo, and
# the next bowler after each over). It prints frame timing for that session and the memory used.
#
# Measure the release-like "benchmark" build; debug builds of Compose run several times slower:
#
#   ./gradlew :app:installBenchmark && scripts/perf/measure_scorepad.sh
#
# CLEAR_DATA=1 wipes the app's data first. It deletes any unfinished match on that device, so it
# is off by default; without it, the script replaces the unfinished match when Setup asks.
set -euo pipefail

PACKAGE="com.gullycricket"
ACTIVITY="$PACKAGE/.MainActivity"
ADB="${ADB:-adb}"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
# shellcheck source=ui_helpers.sh
source "$(dirname "$0")/ui_helpers.sh"

echo "Device: $(shell getprop ro.product.model), Android $(shell getprop ro.build.version.release), screen $(screen_size)"
echo
if [[ "${CLEAR_DATA:-0}" == 1 ]]; then shell pm clear "$PACKAGE" >/dev/null; fi

# 1. Start a match from Setup -------------------------------------------------------------------
shell am start -W -S -n "$ACTIVITY" >/dev/null
sleep 2
tap_tag setup_team_one_field
shell input text "Gully%sKings"
tap_tag setup_team_two_field
shell input text "Street%sTigers"
shell input keyevent 4  # close the keyboard
tap_tag setup_overs_quick_pick_4
tap_tag setup_start_button
sleep 1
dump_ui
replace="$(centre_of_text "Start new")"
if [[ -n "$replace" ]]; then
  echo "Replacing the unfinished match on this device."
  shell input tap $replace
  sleep 1
fi

# 2. Openers and bowler ---------------------------------------------------------------------------
tap_tag scorepad_pick_striker_0
tap_tag scorepad_pick_non_striker_1
tap_tag scorepad_pick_bowler_0
sleep 1

# The keys stay put at the bottom, so find them once and then tap as fast as adb allows.
# (Plain variables, not an associative array: macOS still ships bash 3.2.)
dump_ui
for tag in scorepad_runs_0 scorepad_runs_1 scorepad_runs_2 scorepad_runs_4 scorepad_runs_6 \
  scorepad_wide scorepad_no_ball scorepad_byes scorepad_wicket scorepad_undo; do
  at="$(centre_of "$tag")"
  [[ -n "$at" ]] || { echo "Key $tag is not on screen" >&2; exit 1; }
  eval "KEY_$tag=\"$at\""
done
press() { local position="KEY_$1"; shell input tap ${!position}; }

shell dumpsys gfxinfo "$PACKAGE" reset >/dev/null
started=$(date +%s)

# 3. Over 1: runs, extras, byes, a wicket (caught, new batter), Undo and the over's last balls.
press scorepad_runs_1; press scorepad_runs_4; press scorepad_wide; press scorepad_runs_0
press scorepad_byes; tap_tag scorepad_byes_2
press scorepad_wicket; tap_tag scorepad_dismissal_caught; tap_tag scorepad_pick_new_batter_2
press scorepad_undo
press scorepad_runs_6; press scorepad_no_ball; press scorepad_runs_2
tap_tag scorepad_pick_bowler_1

# 4. Over 2: six quick legal balls, then the next bowler.
for key in scorepad_runs_1 scorepad_runs_1 scorepad_runs_4 scorepad_runs_0 scorepad_runs_2 scorepad_runs_6; do
  press "$key"
done
tap_tag scorepad_pick_bowler_0

ended=$(date +%s)
echo "Scored two overs (with pickers and Undo) in $((ended - started)) s of tapping."
print_frame_stats
print_main_thread
print_memory
