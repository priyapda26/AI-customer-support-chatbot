"""Terminal client for the chatbot API.

Usage:
    python scripts/chat_cli.py
    python scripts/chat_cli.py --base-url http://localhost:8080

Type /quit to leave.
"""
import argparse
import sys

import requests


def main() -> None:
    parser = argparse.ArgumentParser(description="Chat with the support bot")
    parser.add_argument("--base-url", default="http://localhost:8080")
    args = parser.parse_args()

    try:
        conversation = requests.post(f"{args.base_url}/api/conversations", timeout=10)
        conversation.raise_for_status()
    except requests.RequestException as exc:
        sys.exit(f"Could not reach the API at {args.base_url}: {exc}")

    conversation_id = conversation.json()["id"]
    print(f"Conversation {conversation_id} started. Type /quit to exit.\n")

    while True:
        try:
            text = input("You: ").strip()
        except (EOFError, KeyboardInterrupt):
            print()
            break
        if text.lower() in {"/quit", "/exit"}:
            break
        if not text:
            continue

        response = requests.post(
            f"{args.base_url}/api/conversations/{conversation_id}/messages",
            json={"content": text},
            timeout=60,
        )
        if response.ok:
            print(f"Bot: {response.json()['assistantMessage']['content']}\n")
        else:
            message = response.json().get("message", response.text)
            print(f"[error {response.status_code}] {message}\n")


if __name__ == "__main__":
    main()
