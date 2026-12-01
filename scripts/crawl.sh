#!/usr/bin/env sh
set -eu

if [ -z "${NUTCH_HOME:-}" ]; then
  echo "Set NUTCH_HOME to an Apache Nutch 1.23 binary installation." >&2
  exit 2
fi

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
PROJECT_DIR=$(CDPATH= cd -- "$SCRIPT_DIR/.." && pwd)
NUTCH_HOME=$(CDPATH= cd -- "$NUTCH_HOME" && pwd)
export NUTCH_CONF_DIR="$PROJECT_DIR/nutch/conf"

python3 "$SCRIPT_DIR/configure-nutch.py"

if [ ! -x "$NUTCH_HOME/bin/crawl" ]; then
  echo "NUTCH_HOME must contain the Nutch 1.23 bin/crawl script." >&2
  exit 2
fi

CRAWL_DIR=${WEBSEARCH_NUTCH_CRAWL_DIR:-"$PROJECT_DIR/nutch/crawl-data"}
ROUNDS=${WEBSEARCH_NUTCH_ROUNDS:-2}
FETCH_LIST_SIZE=${WEBSEARCH_NUTCH_FETCH_LIST_SIZE:-20}

case "$ROUNDS:$FETCH_LIST_SIZE" in
  *[!0-9:]*|0:*|*:0)
    echo "WEBSEARCH_NUTCH_ROUNDS and WEBSEARCH_NUTCH_FETCH_LIST_SIZE must be positive integers." >&2
    exit 2
    ;;
esac

"$NUTCH_HOME/bin/crawl" \
  -i \
  -s "$PROJECT_DIR/nutch/seeds" \
  "$CRAWL_DIR" \
  "$ROUNDS" \
  --num-threads 1 \
  --size-fetchlist "$FETCH_LIST_SIZE"
