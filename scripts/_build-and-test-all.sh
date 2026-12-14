#! /bin/bash

set -e

VARIANT=${1?"usage: $0 <variant> [gradle arguments...]"}
shift
# Capitalised without Bash 4's ${VARIANT^}, so that it works with macOS's Bash 3.2
VARIANT_TASK=test$(echo "${VARIANT:0:1}" | tr '[:lower:]' '[:upper:]')${VARIANT:1}

GRADLE_ARGS=("$@")

export EVENTUATE_EVENT_TRACKER_ITERATIONS=160


./gradlew ${GRADLE_ARGS[@]+"${GRADLE_ARGS[@]}"} testClasses

function compose() {
  ./gradlew "${VARIANT}Compose$1"
}

compose Down
compose Up

./gradlew ${GRADLE_ARGS[@]+"${GRADLE_ARGS[@]}"} build -x test "$VARIANT_TASK"

compose Down

export USE_DB_ID=true
export EVENTUATE_OUTBOX_ID=1

compose Up

./gradlew ${GRADLE_ARGS[@]+"${GRADLE_ARGS[@]}"} "${VARIANT_TASK}DbId"

compose Down
