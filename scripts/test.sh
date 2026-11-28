#!/usr/bin/env bash
# Chạy unit test (và tuỳ chọn build APK), chỉ in phần tóm tắt: số test, số lỗi, và các test hỏng.
#
#   scripts/test.sh            # test cả 3 module
#   scripts/test.sh domain     # chỉ một module: domain | data | app
#   scripts/test.sh --build    # test cả 3 module rồi build APK debug
#
# Mã thoát khác 0 nếu biên dịch lỗi hoặc có test hỏng.
set -uo pipefail
cd "$(dirname "$0")/.."

# JDK: dùng JAVA_HOME nếu đã đặt, không thì tìm JDK 21 (hoặc 17) trên máy.
if [ -z "${JAVA_HOME:-}" ]; then
  JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || /usr/libexec/java_home -v 17 2>/dev/null || true)"
  export JAVA_HOME
fi

build=false
modules=()
for arg in "$@"; do
  case "$arg" in
    --build) build=true ;;
    domain) modules+=(":domain:test") ;;
    data) modules+=(":data:testDebugUnitTest") ;;
    app) modules+=(":app:testDebugUnitTest") ;;
    *) echo "Không hiểu tham số: $arg" >&2; exit 2 ;;
  esac
done
[ ${#modules[@]} -eq 0 ] && modules=(":domain:test" ":data:testDebugUnitTest" ":app:testDebugUnitTest")
$build && modules+=(":app:assembleDebug")

# Xoá kết quả cũ để tóm tắt chỉ phản ánh lần chạy này.
rm -rf domain/build/test-results data/build/test-results app/build/test-results

log="$(mktemp)"
./gradlew --console=plain -q "${modules[@]}" >"$log" 2>&1
status=$?

# Lỗi biên dịch: in các dòng "e:" (ngắn gọn hơn toàn bộ log Gradle).
if grep -q '^e: ' "$log"; then
  echo "LỖI BIÊN DỊCH:"
  grep '^e: ' "$log" | sed 's#file://'"$PWD"'/##' | head -20
  rm -f "$log"
  exit 1
fi

python3 - <<'PY'
import glob, html, re
total = failed = skipped = 0
fails = []
for path in sorted(glob.glob('*/build/test-results/*/*.xml')):
    s = open(path, encoding='utf-8').read()
    m = re.search(r'tests="(\d+)" skipped="(\d+)" failures="(\d+)" errors="(\d+)"', s)
    if not m:
        continue
    total += int(m.group(1)); skipped += int(m.group(2)); failed += int(m.group(3)) + int(m.group(4))
    for x in re.finditer(r'<testcase name="([^"]*)" classname="([^"]*)"[^>]*>\s*<(?:failure|error) message="([^"]*)"', s):
        fails.append((x.group(2).split('.')[-1], html.unescape(x.group(1)), html.unescape(x.group(3)).strip()[:600]))
print(f"{total} test, {failed} hỏng, {skipped} bỏ qua (công cụ soạn dữ liệu)")
for cls, name, msg in fails:
    print(f"\n✗ {cls} › {name}\n  {msg}")
PY

if [ $status -ne 0 ] && ! grep -q 'There were failing tests' "$log"; then
  echo; echo "Gradle báo lỗi:"; grep -v '^\s*$' "$log" | tail -15
fi
$build && [ $status -eq 0 ] && echo "APK: app/build/outputs/apk/debug/app-debug.apk"
rm -f "$log"
exit $status
