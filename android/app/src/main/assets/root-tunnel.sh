#!/system/bin/sh
# Private SVC session: only our chains, rule and routing table are changed.
set -e
BIN="$1"; CFG="$2"; APP_UID="$3"; APP_PID="$4"; SPLIT="${5:-all}"; UIDS="${6:--}"
case "$SPLIT" in all|include|exclude) ;; *) exit 1 ;; esac
case "$UIDS" in *[!0-9,-]*) exit 1 ;; esac
TUN=svcroot0; TABLE=51888; PRIORITY=1000; MARK=0x20000000/0x20000000
CHAIN="SVC_ROOT_$APP_UID"
LOCK="/data/local/tmp/svc-root-$APP_UID.lock"
CHILD=; WATCH=; OWN4=0; OWN6=0; ROUTES=0
if [ -d "$LOCK" ]; then
 OLD_PID=$(cat "$LOCK/pid" 2>/dev/null || true)
 OLD_HELPER=$(cat "$LOCK/helper" 2>/dev/null || true)
 LIVE=0
 for old in "$OLD_PID" "$OLD_HELPER";do
  case "$old" in ''|*[!0-9]*) continue ;; esac
  if [ "$old" -gt 1 ] && kill -0 "$old" 2>/dev/null;then LIVE=1;fi
 done
 if [ "$LIVE" = 0 ];then
  iptables -w 3 -t mangle -D OUTPUT -j "$CHAIN" 2>/dev/null || true
  iptables -w 3 -t mangle -F "$CHAIN" 2>/dev/null || true
  iptables -w 3 -t mangle -X "$CHAIN" 2>/dev/null || true
  ip6tables -w 3 -t mangle -D OUTPUT -j "$CHAIN" 2>/dev/null || true
  ip6tables -w 3 -t mangle -F "$CHAIN" 2>/dev/null || true
  ip6tables -w 3 -t mangle -X "$CHAIN" 2>/dev/null || true
  ip rule del priority "$PRIORITY" fwmark "$MARK" table "$TABLE" 2>/dev/null || true
  ip -6 rule del priority 1001 not uidrange "$APP_UID-$APP_UID" table "$TABLE" 2>/dev/null || true
  ip -6 rule del priority "$PRIORITY" fwmark "$MARK" table "$TABLE" 2>/dev/null || true
  ip route del default dev "$TUN" table "$TABLE" 2>/dev/null || true
  ip -6 route del default dev "$TUN" table "$TABLE" 2>/dev/null || true
  rm -f "$LOCK/pid" "$LOCK/helper";rmdir "$LOCK" 2>/dev/null || true
 fi
fi
mkdir -m 700 "$LOCK" 2>/dev/null || { echo 'ERROR root-session-busy'; exit 1; }
echo $$ > "$LOCK/pid"
cleanup() {
 trap - EXIT HUP INT TERM
 [ -z "$WATCH" ] || kill "$WATCH" 2>/dev/null || true
 if [ "$OWN4" = 1 ]; then iptables -w 3 -t mangle -D OUTPUT -j "$CHAIN" 2>/dev/null || true; fi
 if [ "$OWN6" = 1 ]; then ip6tables -w 3 -t mangle -D OUTPUT -j "$CHAIN" 2>/dev/null || true; fi
 if [ "$OWN4" = 1 ]; then iptables -w 3 -t mangle -F "$CHAIN" 2>/dev/null || true; iptables -w 3 -t mangle -X "$CHAIN" 2>/dev/null || true; fi
 if [ "$OWN6" = 1 ]; then ip6tables -w 3 -t mangle -F "$CHAIN" 2>/dev/null || true; ip6tables -w 3 -t mangle -X "$CHAIN" 2>/dev/null || true; fi
 if [ "$ROUTES" = 1 ]; then
  ip rule del priority "$PRIORITY" fwmark "$MARK" table "$TABLE" 2>/dev/null || true
  ip -6 rule del priority 1001 not uidrange "$APP_UID-$APP_UID" table "$TABLE" 2>/dev/null || true
  ip -6 rule del priority "$PRIORITY" fwmark "$MARK" table "$TABLE" 2>/dev/null || true
  ip route del default dev "$TUN" table "$TABLE" 2>/dev/null || true
  ip -6 route del default dev "$TUN" table "$TABLE" 2>/dev/null || true
 fi
 [ -z "$CHILD" ] || kill "$CHILD" 2>/dev/null || true
 [ -z "$CHILD" ] || wait "$CHILD" 2>/dev/null || true
 rm -f "$LOCK/pid" "$LOCK/helper"; rmdir "$LOCK" 2>/dev/null || true
 echo STOPPED
}
trap cleanup EXIT
trap 'exit 1' HUP INT TERM
[ "$(id -u)" = 0 ] || { echo 'ERROR root-required'; exit 1; }
[ -z "$(ip route show table "$TABLE" 2>/dev/null)" ] && [ -z "$(ip -6 route show table "$TABLE" 2>/dev/null)" ] || { echo 'ERROR routing-table-busy'; exit 1; }
if ip link show "$TUN" >/dev/null 2>&1; then echo 'ERROR interface-busy'; exit 1; fi
iptables -w 3 -t mangle -N "$CHAIN"; OWN4=1
ip6tables -w 3 -t mangle -N "$CHAIN"; OWN6=1
"$BIN" "$CFG" >/dev/null 2>&1 & CHILD=$!
echo "$CHILD" > "$LOCK/helper"
for n in 1 2 3 4 5 6 7 8 9 10; do
 ip link show "$TUN" >/dev/null 2>&1 && break
 kill -0 "$CHILD" 2>/dev/null || { echo 'ERROR tunnel-helper-exited'; exit 1; }
 sleep .3
done
ip link show "$TUN" >/dev/null 2>&1 || { echo 'ERROR tunnel-interface-missing'; exit 1; }
echo 0 > "/proc/sys/net/ipv4/conf/$TUN/rp_filter"
ip link set "$TUN" up
ROUTES=1
ip route add default dev "$TUN" table "$TABLE"
ip -6 route add default dev "$TUN" table "$TABLE"
ip rule add priority "$PRIORITY" fwmark "$MARK" table "$TABLE"
ip -6 rule add priority "$PRIORITY" fwmark "$MARK" table "$TABLE"
for IPT in iptables ip6tables; do
 "$IPT" -w 3 -t mangle -A "$CHAIN" -m owner --uid-owner "$APP_UID" -j RETURN
 if [ "$SPLIT" = exclude ];then
  for uid in $(echo "$UIDS" | tr ',' ' ');do [ "$uid" = - ] || "$IPT" -w 3 -t mangle -A "$CHAIN" -m owner --uid-owner "$uid" -j RETURN;done
 elif [ "$SPLIT" = include ];then
  for uid in $(echo "$UIDS" | tr ',' ' ');do [ "$uid" = - ] || "$IPT" -w 3 -t mangle -A "$CHAIN" -m owner --uid-owner "$uid" -j MARK --set-xmark "$MARK";done
  "$IPT" -w 3 -t mangle -A "$CHAIN" -m mark ! --mark "$MARK" -j RETURN
 fi
 # DNS must reach SVC even when Android uses a LAN resolver.
 "$IPT" -w 3 -t mangle -A "$CHAIN" -p udp --dport 53 -j MARK --set-xmark "$MARK"
 "$IPT" -w 3 -t mangle -A "$CHAIN" -p tcp --dport 53 -j MARK --set-xmark "$MARK"
 "$IPT" -w 3 -t mangle -A "$CHAIN" -m mark --mark "$MARK" -j RETURN
 if [ "$IPT" = iptables ]; then
  for CIDR in 0.0.0.0/8 10.0.0.0/8 127.0.0.0/8 169.254.0.0/16 172.16.0.0/12 192.168.0.0/16 224.0.0.0/4 240.0.0.0/4; do "$IPT" -w 3 -t mangle -A "$CHAIN" -d "$CIDR" -j RETURN; done
 else
  for CIDR in ::1/128 fe80::/10 fc00::/7 ff00::/8; do "$IPT" -w 3 -t mangle -A "$CHAIN" -d "$CIDR" -j RETURN; done
 fi
 "$IPT" -w 3 -t mangle -A "$CHAIN" -j MARK --set-xmark "$MARK"
done
# EOF on the app-owned pipe, app death or helper death removes the session.
PARENT=$$
(while kill -0 "$APP_PID" 2>/dev/null && kill -0 "$CHILD" 2>/dev/null; do sleep 1; done; kill -TERM "$PARENT" 2>/dev/null) & WATCH=$!
echo READY
while IFS= read -r COMMAND; do
 case "$COMMAND" in
  ACTIVATE)
   [ "$SPLIT" != all ] || ip -6 rule add priority 1001 not uidrange "$APP_UID-$APP_UID" table "$TABLE"
   iptables -w 3 -t mangle -I OUTPUT 1 -j "$CHAIN"
   ip6tables -w 3 -t mangle -I OUTPUT 1 -j "$CHAIN"
   echo ACTIVE
   ;;
  STOP) exit 0 ;;
  *) echo 'ERROR invalid-command'; exit 1 ;;
 esac
done
