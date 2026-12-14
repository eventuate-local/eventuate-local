#! /bin/bash

set -e

export database=mssql
export SPRING_PROFILES_ACTIVE=mssql

./scripts/_build-and-test-all.sh mssql "$@"