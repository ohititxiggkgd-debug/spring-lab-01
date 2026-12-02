# Helpers for collecting report evidence. Sourced by the per-lab scripts.
set +e
ROOT=$(pwd)
OUT=$ROOT/evidence
mkdir -p "$OUT"

# build <dir>
build() { (cd "$1" && chmod +x mvnw && ./mvnw -B -ntp -q package -DskipTests); }

# start <jar> <log> [args...]  — starts the app, waits for "Started", PID in $APP_PID
start() {
  jar=$1; log=$2; shift 2
  java -jar "$jar" "$@" > "$log" 2>&1 &
  APP_PID=$!
  for i in $(seq 1 90); do
    grep -q "Started " "$log" && return 0
    grep -q "APPLICATION FAILED TO START" "$log" && sleep 2 && return 1
    kill -0 $APP_PID 2>/dev/null || return 1
    sleep 1
  done
  return 1
}

stop() { kill -TERM $APP_PID 2>/dev/null; wait $APP_PID 2>/dev/null; sleep 1; }

# cmd <file> <shell command> — prints "$ command" and its output into the file
cmd() { f=$1; shift; { echo "\$ $*"; eval "$@"; echo; echo; } >> "$f" 2>&1; }

# shot <png> <url> [width] [height] — a real browser screenshot (headless Chrome)
shot() {
  google-chrome --headless=new --no-sandbox --disable-gpu --hide-scrollbars \
    --window-size=${3:-1100},${4:-650} --screenshot="$1" "$2" >/dev/null 2>&1
}

# jshot <png> <url> [height] — a JSON response in Chrome's viewer: narrow and 2x, so the wrapped text is legible
jshot() {
  google-chrome --headless=new --no-sandbox --disable-gpu --hide-scrollbars --force-device-scale-factor=2 \
    --window-size=640,${3:-200} --screenshot="$1" "$2" >/dev/null 2>&1
}

# hshot <png> <html-file> [w] [h] — render a page body saved with curl (keeps the user's session), styles from the app
hshot() {
  sed -i 's#<head>#<head><base href="http://localhost:8080/">#' "$2"
  shot "$1" "file://$2" ${3:-1000} ${4:-500}
}

# token — the CSRF token from an HTML page on stdin (attribute order differs between pages)
token() { grep -o '<input[^>]*name="_csrf"[^>]*>' | head -1 | grep -o 'value="[^"]*"' | sed 's/value="//;s/"//'; }

# mark <log> — remember the current length of the log; since <log> — print what was added after the mark
mark() { MARK=$(wc -l < "$1"); }
since() { sleep 0.7; tail -n +$((MARK + 1)) "$1"; }

# strip Spring log prefixes down to "LEVEL logger : message"
short() { sed -E 's/^[0-9T:.+-]+Z? +([A-Z]+) [0-9]+ --- \[[^]]*\] \[ *([^]]*)\] ([^ ]+) +: /\1 [\2] \3 : /'; }
