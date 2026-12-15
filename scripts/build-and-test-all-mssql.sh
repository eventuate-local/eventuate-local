#! /bin/bash

set -e

export database=mssql

./scripts/_build-and-test-all.sh mssql "$@"