#!/bin/bash

dir="$( dirname -- "$( readlink -f -- "$0"; )"; )"
start=$(date +"%s")

log() {
  echo "[$(date +"%s")] ${1}"
}

pushd "${dir}" > /dev/null || exit 1

  shopt -s nullglob
  jars=(target/*-uber-jar.jar)
  if (( ${#jars[@]} == 0 )); then
    echo "Error: No shaded *-uber-jar.jar found in target/. Run 'mvn package -DskipTests' first." >&2
    popd > /dev/null || true
    exit 1
  fi

  log "Starting Test execution from Shade Jar (${jars[0]}) ..."
  CI="${CI:-true}" \
  SUITE="${SUITE:-test}" \
  POOL="${POOL:-}" \
  PLATFORM="${PLATFORM:-Chrome}" \
  HEADLESS="${HEADLESS:-true}" \
  RESILIENT_MODE="${RESILIENT_MODE:-true}" \
  java \
    --enable-native-access=ALL-UNNAMED \
    -XX:+UseCompactObjectHeaders \
    -Djava.awt.headless="${HEADLESS:-true}" \
    -jar "${jars[0]}"
  code=$?

  # Wait for detached post-processing to acquire and release lock
  java -cp "${jars[0]}" works.lysenko.base.core.RunLocks 0
  log "Post-processing complete!"

popd > /dev/null || exit 1

finish=$(date +"%s")
runtime=$(( finish - start ))
log "Test execution took ${runtime} seconds"
exit ${code}
