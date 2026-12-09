#!/system/bin/sh
set -eu
UID_OWNER="$1"; PARENT_PID="$2"; QUEUE="$3"; TRAFFIC="$4"; TCP_PORTS="$5"; UDP_PORTS="$6"; PROBE_ONLY="$7";shift 7
CHAIN="SVC_SDP_$UID_OWNER"; IN_CHAIN="${CHAIN}_I"
LOCK="/data/local/tmp/svc-sdp-$UID_OWNER.lock"
CHILD=; WATCH=; OWN4=0; OWN6=0
remove_rules(){
 for tool in iptables ip6tables;do
  "$tool" -w 3 -t mangle -D OUTPUT -j "$CHAIN" 2>/dev/null || true
  "$tool" -w 3 -t mangle -D INPUT -j "$IN_CHAIN" 2>/dev/null || true
  for chain in "$CHAIN" "$IN_CHAIN";do "$tool" -w 3 -t mangle -F "$chain" 2>/dev/null || true;"$tool" -w 3 -t mangle -X "$chain" 2>/dev/null || true;done
 done
}
if [ -d "$LOCK" ];then
 LIVE=0
 for old in "$(cat "$LOCK/pid" 2>/dev/null || true)" "$(cat "$LOCK/helper" 2>/dev/null || true)";do
  case "$old" in ''|*[!0-9]*) continue ;; esac
  if [ "$old" -gt 1 ] && kill -0 "$old" 2>/dev/null;then LIVE=1;fi
 done
 if [ "$LIVE" = 0 ];then remove_rules;rm -f "$LOCK/pid" "$LOCK/helper";rmdir "$LOCK" 2>/dev/null || true;fi
fi
mkdir -m 700 "$LOCK" 2>/dev/null || { echo 'ERROR busy';exit 1; }
echo $$ > "$LOCK/pid"
cleanup(){
 trap - EXIT HUP INT TERM
 [ -z "$WATCH" ] || kill "$WATCH" 2>/dev/null || true
 if [ "$OWN4" = 1 ] || [ "$OWN6" = 1 ];then remove_rules;fi
 [ -z "$CHILD" ] || kill "$CHILD" 2>/dev/null || true
 [ -z "$CHILD" ] || wait "$CHILD" 2>/dev/null || true
 rm -f "$LOCK/pid" "$LOCK/helper";rmdir "$LOCK" 2>/dev/null || true
}
trap cleanup EXIT
trap 'exit 1' HUP INT TERM
[ "$(id -u)" = 0 ] || { echo 'ERROR root';exit 1; }
"$@" & CHILD=$!
echo "$CHILD" > "$LOCK/helper"
SHELL_PID=$$
(
 while kill -0 "$CHILD" 2>/dev/null && kill -0 "$PARENT_PID" 2>/dev/null;do
  state=$(cut -d ' ' -f 3 "/proc/$CHILD/stat" 2>/dev/null || true)
  [ "$state" != Z ] || break
  sleep 1
 done
 kill -TERM "$SHELL_PID" 2>/dev/null || true
) & WATCH=$!
READY=0
for n in 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19 20;do
 if grep -q "^ *$QUEUE " /proc/net/netfilter/nfnetlink_queue 2>/dev/null;then READY=1;break;fi
 kill -0 "$CHILD" 2>/dev/null || break
 sleep .1
done
[ "$READY" = 1 ] || { echo 'ERROR nfqueue';exit 1; }
for tool in iptables ip6tables;do
 "$tool" -w 3 -t mangle -N "$CHAIN"
 if [ "$tool" = iptables ];then OWN4=1;else OWN6=1;fi
 "$tool" -w 3 -t mangle -N "$IN_CHAIN"
 for direction in out in;do
  if [ "$direction" = out ];then chain="$CHAIN";hook=OUTPUT;address=-d;portflag=--dport;else chain="$IN_CHAIN";hook=INPUT;address=-s;portflag=--sport;fi
  "$tool" -w 3 -t mangle -A "$chain" -m mark --mark 0x40000000/0x40000000 -j RETURN
  if [ "$PROBE_ONLY" = 1 ];then
   if [ "$direction" = out ];then
    "$tool" -w 3 -t mangle -A "$chain" -m owner ! --uid-owner "$UID_OWNER" -j RETURN
    "$tool" -w 3 -t mangle -A "$chain" -j CONNMARK --set-xmark 0x10000000/0x10000000
   else "$tool" -w 3 -t mangle -A "$chain" -m connmark ! --mark 0x10000000/0x10000000 -j RETURN;fi
  fi
  case "$tool" in
   iptables) private='0.0.0.0/8 10.0.0.0/8 127.0.0.0/8 169.254.0.0/16 172.16.0.0/12 192.168.0.0/16 224.0.0.0/4' ;;
   *) private='::1/128 fc00::/7 fe80::/10 ff00::/8' ;;
  esac
  for subnet in $private;do "$tool" -w 3 -t mangle -A "$chain" "$address" "$subnet" -j RETURN;done
  for port in $TCP_PORTS;do "$tool" -w 3 -t mangle -A "$chain" -p tcp "$portflag" "$port" -j NFQUEUE --queue-num "$QUEUE" --queue-bypass;done
  for port in $UDP_PORTS;do "$tool" -w 3 -t mangle -A "$chain" -p udp "$portflag" "$port" -j NFQUEUE --queue-num "$QUEUE" --queue-bypass;done
  "$tool" -w 3 -t mangle -A "$hook" -j "$chain"
 done
done
echo READY
while IFS= read -r command;do [ "$command" != STOP ] || exit 0;done
