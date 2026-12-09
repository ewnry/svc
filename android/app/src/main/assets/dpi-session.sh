#!/system/bin/sh
set -eu
CHILD=
WATCH=
cleanup(){
 trap - EXIT HUP INT TERM
 [ -z "$WATCH" ] || kill "$WATCH" 2>/dev/null || true
 [ -z "$CHILD" ] || kill "$CHILD" 2>/dev/null || true
 [ -z "$CHILD" ] || wait "$CHILD" 2>/dev/null || true
}
trap cleanup EXIT
trap 'exit 1' HUP INT TERM
"$@" & CHILD=$!
SHELL_PID=$$
(
 while kill -0 "$CHILD" 2>/dev/null; do
  state=$(cut -d ' ' -f 3 "/proc/$CHILD/stat" 2>/dev/null || true)
  [ "$state" != Z ] || break
  sleep 1
 done
 kill -TERM "$SHELL_PID" 2>/dev/null || true
) & WATCH=$!
while IFS= read -r command; do
 [ "$command" != STOP ] || exit 0
done
