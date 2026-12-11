#!/usr/bin/env bash
set -euo pipefail

: "${BACHAO_QA_EMAIL:?Missing the QA account email}"
: "${BACHAO_QA_PASSWORD:?Missing the QA account password}"
email=$(printf '%s' "$BACHAO_QA_EMAIL" | base64 -w0)
password=$(printf '%s' "$BACHAO_QA_PASSWORD" | base64 -w0)
printf '::add-mask::%s\n' "$email" "$password"

package=com.rohan.bachao
runner="$package.test/androidx.test.runner.AndroidJUnitRunner"

run_test() {
  local test_name=$1
  shift
  adb shell am force-stop "$package"
  local output
  output=$(adb shell am instrument -w -e liveAuth true \
    -e class "com.rohan.bachao.auth.LiveLoginTest#$test_name" "$@" "$runner")
  if ! grep -Eq 'OK \(1 test\)' <<< "$output"; then
    printf 'Android auth check failed: %s\n' "$test_name" >&2
    return 1
  fi
  printf 'Android auth check passed: %s\n' "$test_name"
}

run_test signInAndRemember -e email "$email" -e password "$password"
run_test restoreAndSignOut
run_test returnsToSignIn
run_test signInWithoutRemembering -e email "$email" -e password "$password"
run_test returnsToSignIn
