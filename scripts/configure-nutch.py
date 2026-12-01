#!/usr/bin/env python3
"""Render Nutch's OpenSearch writer config without changing the Nutch install."""

import os
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
TEMPLATE = ROOT / "nutch" / "conf" / "index-writers.xml.template"
OUTPUT = ROOT / "nutch" / "conf" / "index-writers.xml"


def main() -> None:
    required = (
        "OPENSEARCH_REST_HOST",
        "OPENSEARCH_REST_PORT",
        "WEBSEARCH_OPENSEARCH_INDEX",
    )
    missing = [key for key in required if not os.environ.get(key, "").strip()]
    if missing:
        raise SystemExit("Missing required environment variables: " + ", ".join(missing))

    rendered = TEMPLATE.read_text(encoding="utf-8")
    for key in required:
        rendered = rendered.replace("{{" + key + "}}", os.environ[key].strip())
    if "{{" in rendered:
        raise SystemExit("Unresolved placeholders remain in the Nutch index writer template")

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(rendered, encoding="utf-8")
    print(f"Generated local Nutch index-writer config: {OUTPUT}")


if __name__ == "__main__":
    main()
