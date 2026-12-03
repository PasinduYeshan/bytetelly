#!/bin/zsh
# Repeatable UI benchmark on a connected Android TV.
# Drives the same remote-control path every run and prints frame statistics.
# Usage: benchmarks/tv-ui-bench.sh <adb-serial> [label]
set -e
SERIAL=${1:?adb serial, e.g. 192.168.1.12:5555}
LABEL=${2:-run}
PKG=com.yeshandev.bytetelly
ADB=${ADB:-adb}
a(){ $ADB -s $SERIAL "$@"; }
k(){ for x in "$@"; do a shell input keyevent $x; sleep 0.35; done; }

a shell am force-stop $PKG
a shell am start -W -n $PKG/.MainActivity | grep -E "TotalTime" | sed "s/^/[$LABEL] cold start /"
sleep 6                      # let the first data load finish
a shell dumpsys gfxinfo $PKG reset > /dev/null
sleep 10                     # Dashboard idle: live graph updating once per second
k DPAD_RIGHT                 # Applications
sleep 3
k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN
k DPAD_UP DPAD_UP DPAD_UP DPAD_UP DPAD_UP DPAD_UP DPAD_UP DPAD_UP DPAD_UP DPAD_UP DPAD_UP DPAD_UP
k BACK DPAD_RIGHT            # History
sleep 3
k DPAD_DOWN DPAD_DOWN DPAD_UP DPAD_UP DPAD_RIGHT  # Settings
sleep 2
k DPAD_DOWN DPAD_DOWN DPAD_DOWN DPAD_DOWN BACK DPAD_LEFT DPAD_LEFT DPAD_LEFT
sleep 4
a shell dumpsys gfxinfo $PKG | grep -E "Total frames|Janky frames:|50th|90th|95th|99th" | sed "s/^/[$LABEL] /"
a shell dumpsys meminfo $PKG | grep "TOTAL PSS" | sed "s/^ */[$LABEL] /"
