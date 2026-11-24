#!/usr/bin/env bash
#
# Measures Match Setup (Screen 1) on a connected phone or emulator:
#   1. cold start: the app process is killed before each launch; median of RUNS launches;
#   2. smoothness: frame timing while the screen is used the way a person uses it (scrolling
#      the form, typing both team names, tapping overs chips, dragging the slider, tapping the
#      players stepper);
#   3. memory (PSS) after that session, and the APK size.
#
# Measure the release-like "benchmark" build. Debug builds of Compose run several times slower
# and say nothing about what users get:
#
#   ./gradlew :app:installBenchmark && scripts/perf/measure_setup_screen.sh
#
# Emulator numbers depend on the computer running it. Compare runs on the same machine, and
# confirm on a real mid-range phone before a release.
#
# CLEAR_DATA=1 wipes the app's data first so every run starts from the same empty form. It
# deletes any unfinished match on that device, so it is off by default.
set -euo pipefail

PACKAGE="com.gullycricket"
ACTIVITY="$PACKAGE/.MainActivity"
RUNS="${RUNS:-10}"
ADB="${ADB:-adb}"
APK="${APK:-app/build/outputs/apk/benchmark/app-benchmark.apk}"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

shell() { "$ADB" shell "$@" | tr -d '\r'; }

# Writes the screen's accessibility tree (test tags appear as resource ids) to $WORK/ui.xml.
dump_ui() {
  shell uiautomator dump /sdcard/setup_ui.xml >/dev/null
  "$ADB" pull /sdcard/setup_ui.xml "$WORK/ui.xml" >/dev/null
}

# Prints "x y" for the centre of the node with this test tag, or nothing if it is off screen.
centre_of() {
  python3 - "$WORK/ui.xml" "$1" <<'EOF'
import re, sys
xml = open(sys.argv[1], encoding="utf-8").read()
for node in re.finditer(r'<node [^>]*>', xml):
    attrs = node.group(0)
    if f'resource-id="{sys.argv[2]}"' in attrs:
        x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', attrs).groups())
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
EOF
}

screen_size() { shell wm size | awk -F': ' '/size/ {print $2}' | tail -1; }

# Scrolls the form down (or up) until the tagged node is on screen, then prints its centre.
find_tag() {
  local tag="$1" direction="${2:-down}" tries=0
  local size width height; size="$(screen_size)"; width="${size%x*}"; height="${size#*x}"
  while (( tries < 8 )); do
    dump_ui
    local at; at="$(centre_of "$tag")"
    if [[ -n "$at" ]]; then echo "$at"; return; fi
    if [[ "$direction" == down ]]; then
      shell input swipe $((width / 2)) $((height * 7 / 10)) $((width / 2)) $((height * 4 / 10)) 300
    else
      shell input swipe $((width / 2)) $((height * 4 / 10)) $((width / 2)) $((height * 7 / 10)) 300
    fi
    tries=$((tries + 1))
  done
  echo "Could not find $tag on screen" >&2; exit 1
}

tap_tag() { local at; at="$(find_tag "$1" "${2:-down}")"; shell input tap $at; }

echo "Device: $(shell getprop ro.product.model), Android $(shell getprop ro.build.version.release), screen $(screen_size)"
echo
if [[ "${CLEAR_DATA:-0}" == 1 ]]; then shell pm clear "$PACKAGE" >/dev/null; fi

# 1. Cold start --------------------------------------------------------------------------------
starts=()
for _ in $(seq "$RUNS"); do
  starts+=("$(shell am start -W -S -n "$ACTIVITY" | awk -F': ' '/TotalTime/ {print $2}')")
done
python3 - "${starts[@]}" <<'EOF'
import statistics, sys
ms = sorted(int(v) for v in sys.argv[1:])
print(f"Cold start ({len(ms)} launches): median {statistics.median(ms):.0f} ms, "
      f"best {ms[0]} ms, worst {ms[-1]} ms")
EOF

# 2. Smoothness --------------------------------------------------------------------------------
shell am start -W -S -n "$ACTIVITY" >/dev/null
sleep 2
size="$(screen_size)"; width="${size%x*}"; height="${size#*x}"
shell dumpsys gfxinfo "$PACKAGE" reset >/dev/null

for _ in 1 2 3; do  # fling through the whole form and back
  for _ in 1 2 3; do shell input swipe $((width / 2)) $((height * 8 / 10)) $((width / 2)) $((height * 2 / 10)) 200; done
  for _ in 1 2 3; do shell input swipe $((width / 2)) $((height * 2 / 10)) $((width / 2)) $((height * 8 / 10)) 200; done
done

tap_tag setup_team_one_field up
shell input text "Gully%sKings"
tap_tag setup_team_two_field
shell input text "Street%sTigers"
shell input keyevent 4  # close the keyboard

for overs in 8 12 16 4 5; do tap_tag "setup_overs_quick_pick_$overs"; done

slider="$(find_tag setup_overs_slider)"
slider_y="${slider#* }"
shell input swipe $((width / 8)) "$slider_y" $((width * 7 / 8)) "$slider_y" 1500
shell input swipe $((width * 7 / 8)) "$slider_y" $((width / 4)) "$slider_y" 1500

for _ in 1 2 3; do tap_tag setup_players_increase; done
for _ in 1 2 3; do tap_tag setup_players_decrease; done
tap_tag setup_batting_first_team_two
tap_tag setup_start_button

shell dumpsys gfxinfo "$PACKAGE" > "$WORK/gfxinfo.txt"
python3 - "$WORK/gfxinfo.txt" <<'EOF'
import re, sys
text = open(sys.argv[1]).read()
def grab(label):
    match = re.search(rf"{label}: ([^\n]+)", text)
    return match.group(1).strip() if match else "?"
print(f"Frames while using the screen: {grab('Total frames rendered')} rendered, "
      f"janky {grab('Janky frames')}")
print(f"Frame time: 50th {grab('50th percentile')}, 90th {grab('90th percentile')}, "
      f"95th {grab('95th percentile')}, 99th {grab('99th percentile')}")
print(f"Causes: slow UI thread {grab('Number Slow UI thread')}, "
      f"missed vsync {grab('Number Missed Vsync')}, "
      f"deadline missed {grab('Number Frame deadline missed')}")
EOF

# 3. Memory and size ---------------------------------------------------------------------------
pss="$(shell dumpsys meminfo "$PACKAGE" | awk '/TOTAL PSS:/ {print $3; exit} /^ *TOTAL / {print $2; exit}')"
echo "Memory after the session: ${pss:-?} KB PSS"
if [[ -f "$APK" ]]; then
  echo "APK size: $(( $(wc -c < "$APK") / 1024 )) KB ($APK)"
fi
