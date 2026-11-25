#!/usr/bin/env bash
#
# Shared helpers for the performance scripts: find a control by its test tag (test tags are
# exposed as resource ids) and tap it, the way a person would. Source this file after setting
# ADB and WORK.

shell() { "$ADB" shell "$@" | tr -d '\r'; }

# Writes the screen's accessibility tree to $WORK/ui.xml.
dump_ui() {
  shell uiautomator dump /sdcard/perf_ui.xml >/dev/null
  "$ADB" pull /sdcard/perf_ui.xml "$WORK/ui.xml" >/dev/null
}

# Prints "x y" for the centre of the node with this test tag, or nothing if it is off screen.
centre_of() {
  python3 - "$WORK/ui.xml" "$1" <<'PY'
import re, sys
xml = open(sys.argv[1], encoding="utf-8").read()
for node in re.finditer(r'<node [^>]*>', xml):
    attrs = node.group(0)
    if f'resource-id="{sys.argv[2]}"' in attrs:
        x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', attrs).groups())
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
}

# Prints "x y" for the centre of the node showing exactly this text. Dialogs are separate
# windows that test tags don't reach, so their buttons are found by text.
centre_of_text() {
  python3 - "$WORK/ui.xml" "$1" <<'PY'
import re, sys
xml = open(sys.argv[1], encoding="utf-8").read()
for node in re.finditer(r'<node [^>]*>', xml):
    attrs = node.group(0)
    if f'text="{sys.argv[2]}"' in attrs:
        x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', attrs).groups())
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
}

screen_size() { shell wm size | awk -F': ' '/size/ {print $2}' | tail -1; }

# Scrolls down (or up) until the tagged node is on screen, then prints its centre.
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

# Prints frame statistics gathered since the last "gfxinfo reset".
print_frame_stats() {
  shell dumpsys gfxinfo "$PACKAGE" > "$WORK/gfxinfo.txt"
  python3 - "$WORK/gfxinfo.txt" <<'PY'
import re, sys
text = open(sys.argv[1]).read()
def grab(label):
    match = re.search(rf"{label}: ([^\n]+)", text)
    return match.group(1).strip() if match else "?"
print(f"Frames: {grab('Total frames rendered')} rendered, janky {grab('Janky frames')}")
print(f"Frame time: 50th {grab('50th percentile')}, 90th {grab('90th percentile')}, "
      f"95th {grab('95th percentile')}, 99th {grab('99th percentile')}")
print(f"Causes: slow UI thread {grab('Number Slow UI thread')}, "
      f"missed vsync {grab('Number Missed Vsync')}, "
      f"deadline missed {grab('Number Frame deadline missed')}")
PY
}

print_memory() {
  local pss
  pss="$(shell dumpsys meminfo "$PACKAGE" | awk '/TOTAL PSS:/ {print $3; exit} /^ *TOTAL / {print $2; exit}')"
  echo "Memory: ${pss:-?} KB PSS"
}

# Main-thread work per frame (input, animation, measure, layout and recording the draw), from
# framestats. On an emulator the GPU dominates total frame time for every app, so this is the
# part that says how heavy the app's own code is.
print_main_thread() {
  shell dumpsys gfxinfo "$PACKAGE" framestats > "$WORK/framestats.txt"
  python3 - "$WORK/framestats.txt" <<'PY'
import statistics, sys
rows, header = [], None
for line in open(sys.argv[1]).read().splitlines():
    if line.startswith("Flags,"):
        header = line.rstrip(",").split(",")
    elif header and line and line[0].isdigit():
        values = line.rstrip(",").split(",")
        if len(values) >= len(header):
            rows.append(dict(zip(header, map(int, values))))
main = []
for row in rows:
    if row.get("Flags", 1) != 0:
        continue
    start = row.get("HandleInputStart") or row.get("AnimationStart")
    end = row.get("SyncQueued")
    if start and end and end > start:
        main.append((end - start) / 1e6)
if main:
    main.sort()
    p90 = main[int(len(main) * 0.9) - 1] if len(main) >= 10 else main[-1]
    print(f"Main thread per frame ({len(main)} frames): median {statistics.median(main):.1f} ms, "
          f"90th {p90:.1f} ms, worst {main[-1]:.1f} ms")
else:
    print("Main thread per frame: no frame data")
PY
}

