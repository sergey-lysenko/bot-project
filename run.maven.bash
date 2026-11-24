#!/bin/bash

dir="$( dirname -- "$( readlink -f -- "$0"; )"; )"
start=$(date +"%s")

log() {
  echo "[$(date +"%s")] ${1}"
}

pushd "${dir}" > /dev/null || exit 1

  log "Starting Test Execution as Maven Build ..."
  mvn install exec:java
  code=$?

  # Wait for detached post-processing to acquire and release lock
  shopt -s nullglob
  jars=(target/*-uber-jar.jar)
  if (( ${#jars[@]} > 0 )); then
    java -cp "${jars[0]}" works.lysenko.base.output.RunLocks 300
    log "Post-processing complete!"
  fi

popd > /dev/null || exit 1

finish=$(date +"%s")
runtime=$(( finish - start ))
log "Test execution took ${runtime} seconds"
exit ${code}
