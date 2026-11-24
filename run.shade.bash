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
  java \
    --enable-native-access=ALL-UNNAMED \
    -XX:+UseCompactObjectHeaders \
    -Djava.awt.headless="${HEADLESS:-true}" \
    -DTEST="${SUITE:-test}" \
    -DPOOL="${POOL:-}" \
    -DPLATFORM="${PLATFORM:-Chrome}" \
    -DHEADLESS="${HEADLESS:-true}" \
    -DRESILIENT_MODE="${RESILIENT_MODE:-true}" \
    -DLOGS_TO_READ="${LOGS_TO_READ:-browser}" \
    -jar "${jars[0]}"
  code=$?

  # Wait for detached post-processing to acquire and release lock
  java -cp "${jars[0]}" works.lysenko.base.output.RunLocks 300
  log "Post-processing complete!"

popd > /dev/null || exit 1

finish=$(date +"%s")
runtime=$(( finish - start ))
log "Test execution took ${runtime} seconds"
exit ${code}
