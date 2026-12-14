#! /bin/bash

set -e

export database=postgres
export SPRING_PROFILES_ACTIVE=postgres

./scripts/_build-and-test-all.sh postgres "$@"