#!/usr/bin/env python3
"""PreToolUse hook: blocks `git commit` if the staged diff adds a literal
credential (password/api key/secret) instead of an env var placeholder.

See the security note in CLAUDE.md: application.properties already carries
an exposed local password, so only *new* hardcoded secrets should trip this.
"""
import json
import re
import subprocess
import sys

PATTERNS = [
    re.compile(r"^\+.*\b(password|passwd|pwd)\s*=\s*(?!\$\{)\S+", re.IGNORECASE | re.MULTILINE),
    re.compile(r"^\+.*\b(api[_-]?key|apikey)\s*[:=]\s*(?!\$\{)['\"]?[A-Za-z0-9_\-]{8,}", re.IGNORECASE | re.MULTILINE),
    re.compile(r"^\+.*\bsecret\s*[:=]\s*(?!\$\{)['\"]?[A-Za-z0-9_\-]{6,}", re.IGNORECASE | re.MULTILINE),
]


def main() -> int:
    try:
        data = json.load(sys.stdin)
    except json.JSONDecodeError:
        return 0

    command = data.get("tool_input", {}).get("command", "")
    if "git commit" not in command:
        return 0

    diff = subprocess.run(
        ["git", "diff", "--cached"], capture_output=True, text=True
    ).stdout

    hits = []
    for pattern in PATTERNS:
        hits.extend(m.group(0).strip() for m in pattern.finditer(diff))

    if hits:
        print(
            "Bloqueado: el commit agrega credenciales en texto plano (usa "
            "variables de entorno / ${...} en su lugar):\n"
            + "\n".join(f"  {h}" for h in hits[:10]),
            file=sys.stderr,
        )
        return 2

    return 0


if __name__ == "__main__":
    sys.exit(main())
