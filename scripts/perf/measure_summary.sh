#!/usr/bin/env bash
#
# Measures the Scorecard Summary (Screen 3) on a connected phone or emulator. It plays a short
# match from Setup (runs, a wide, wickets with their pickers, and both innings ended from the
# menu), then measures two things: the frames from ending the match to the Summary on screen
# (the result is saved to history in between), and scrolling the full scorecard up and down.
# It prints frame timing for each, and the memory used.
#
# Measure the release-like "benchmark" build; debug builds of Compose run several times slower:
#
#   ./gradlew :app:installBenchmark && scripts/perf/measure_summary.sh
#
# CLEAR_DATA=1 wipes the app's data first. It deletes any unfinished match and the match history
# on that device, so it is off by default; without it, the script replaces the unfinished match
# when Setup asks.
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

# Taps a button in a menu or dialog. They are separate windows that test tags don't reach, so
# their buttons are found by text.
tap_text() {
  dump_ui
  local at; at="$(centre_of_text "$1")"
  [[ -n "$at" ]] || { echo "\"$1\" is not on screen" >&2; exit 1; }
  shell input tap $at
  sleep 1
}

# Opens the scorepad's menu and picks "End innings"; the confirmation dialog opens.
ask_to_end_innings() {
  tap_tag scorepad_menu_button
  sleep 1
  tap_text "End innings"
}

# 1. A 4-over match from Setup ------------------------------------------------------------------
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

# 2. First innings: an over and a bit, with a wicket, then the umpire ends it -------------------
tap_tag scorepad_pick_striker_0
tap_tag scorepad_pick_non_striker_1
tap_tag scorepad_pick_bowler_0
sleep 1
dump_ui
for tag in scorepad_runs_0 scorepad_runs_1 scorepad_runs_2 scorepad_runs_4 scorepad_runs_6 \
  scorepad_wide scorepad_wicket; do
  at="$(centre_of "$tag")"
  [[ -n "$at" ]] || { echo "Key $tag is not on screen" >&2; exit 1; }
  eval "KEY_$tag=\"$at\""
done
press() { local position="KEY_$1"; shell input tap ${!position}; }

press scorepad_runs_4; press scorepad_runs_1; press scorepad_runs_6
press scorepad_wicket; tap_tag scorepad_dismissal_bowled; tap_tag scorepad_pick_new_batter_2
press scorepad_runs_2; press scorepad_runs_1
tap_tag scorepad_pick_bowler_1
press scorepad_runs_4; press scorepad_wide; press scorepad_runs_0
ask_to_end_innings
tap_text "End innings"

# 3. Second innings, ended by the umpire: the match is over -------------------------------------
tap_tag scorepad_start_second_innings
tap_tag scorepad_pick_striker_0
tap_tag scorepad_pick_non_striker_1
tap_tag scorepad_pick_bowler_0
press scorepad_runs_1; press scorepad_runs_4
press scorepad_wicket; tap_tag scorepad_dismissal_caught; tap_tag scorepad_pick_new_batter_2
press scorepad_runs_6
ask_to_end_innings

# 4. Ending the match opens the Summary, saving the result on the way ---------------------------
dump_ui
confirm="$(centre_of_text "End innings")"
[[ -n "$confirm" ]] || { echo "The end-the-match dialog is not on screen" >&2; exit 1; }
shell dumpsys gfxinfo "$PACKAGE" reset >/dev/null
shell input tap $confirm
sleep 3
dump_ui
[[ -n "$(centre_of summary_headline)" ]] || { echo "The Summary did not open" >&2; exit 1; }
echo "Ending the match and opening the Summary:"
print_frame_stats
print_main_thread
echo

# 5. Scrolling the whole scorecard down and back up ---------------------------------------------
size="$(screen_size)"; width="${size%x*}"; height="${size#*x}"
shell dumpsys gfxinfo "$PACKAGE" reset >/dev/null
for _ in 1 2 3 4 5; do
  shell input swipe $((width / 2)) $((height * 7 / 10)) $((width / 2)) $((height * 3 / 10)) 250
done
for _ in 1 2 3 4 5; do
  shell input swipe $((width / 2)) $((height * 3 / 10)) $((width / 2)) $((height * 7 / 10)) 250
done
sleep 1
echo "Scrolling the scorecard (10 flings):"
print_frame_stats
print_main_thread
print_memory
