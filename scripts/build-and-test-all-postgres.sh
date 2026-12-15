#! /bin/bash

set -e

export database=postgres

./scripts/_build-and-test-all.sh postgres "$@"