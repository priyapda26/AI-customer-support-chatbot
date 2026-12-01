"""Load the sample FAQ knowledge base into a running chatbot API.

Usage:
    python scripts/seed_faqs.py
    python scripts/seed_faqs.py --base-url http://localhost:8080
"""
import argparse
import json
from pathlib import Path

import requests


def main() -> None:
    parser = argparse.ArgumentParser(description="Seed FAQ entries")
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--file", default=str(Path(__file__).with_name("faqs.json")))
    args = parser.parse_args()

    faqs = json.loads(Path(args.file).read_text(encoding="utf-8"))
    existing = {f["question"].lower() for f in requests.get(f"{args.base_url}/api/faqs", timeout=10).json()}

    created = skipped = 0
    for faq in faqs:
        if faq["question"].lower() in existing:
            skipped += 1
            continue
        response = requests.post(f"{args.base_url}/api/faqs", json=faq, timeout=10)
        response.raise_for_status()
        created += 1

    print(f"Created {created} FAQ entries, skipped {skipped} that already existed.")


if __name__ == "__main__":
    main()
