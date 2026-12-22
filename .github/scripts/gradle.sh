#!/usr/bin/env bash
# Runs ./gradlew, and runs it again only when Maven Central answered 429 (Too Many
# Requests), which it often does to shared build machines. Any other failure is final.
set -uo pipefail
log=$(mktemp)
trap 'rm -f "$log"' EXIT
for attempt in 1 2 3 4 5; do
  ./gradlew "$@" 2>&1 | tee "$log"
  status=${PIPESTATUS[0]}
  if [ "$status" -eq 0 ] || ! grep -q "status code 429" "$log"; then
    exit "$status"
  fi
  echo "Maven Central is limiting requests; attempt $attempt of 5 failed."
  sleep $((attempt * 15))
done
exit "$status"
