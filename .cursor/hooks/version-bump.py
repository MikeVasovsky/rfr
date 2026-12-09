#!/usr/bin/env python3
"""stop: dirty module code without a version bump vs HEAD → follow-up reminder."""

from __future__ import annotations

import json
import re
import subprocess
import sys
from pathlib import Path

GRADLE_VERSION = re.compile(r"^version\s*=\s*['\"]([^'\"]+)['\"]", re.M)
PACKAGE_VERSION = re.compile(r'"version"\s*:\s*"([^"]+)"')

MODULES: tuple[tuple[str, str, str], ...] = (
    ("rfr-api", "build.gradle", "gradle"),
    ("rfr-auth", "build.gradle", "gradle"),
    ("rfr-e2e", "build.gradle", "gradle"),
    ("rfr-gql-client", "package.json", "npm"),
)

DOC_SUFFIXES = (".md", ".mdc")
IGNORE_PATH_PARTS = (
    "/allure-results/",
    "/build/",
    "/.gradle/",
    "/node_modules/",
    "/dist/",
)
IGNORE_SUFFIXES = (".zip", ".bak", ".log")


def _emit(payload: dict) -> None:
    json.dump(payload, sys.stdout)
    sys.stdout.write("\n")


def _workspace_root(payload: dict) -> Path:
    roots = payload.get("workspace_roots")
    if isinstance(roots, list) and roots:
        return Path(str(roots[0])).resolve()
    return Path.cwd().resolve()


def _run(cmd: list[str], *, cwd: Path) -> tuple[int, str]:
    try:
        proc = subprocess.run(
            cmd,
            cwd=cwd,
            capture_output=True,
            text=True,
            timeout=30,
            check=False,
        )
    except (OSError, subprocess.TimeoutExpired) as exc:
        return 1, str(exc)
    out = (proc.stdout or "") + (proc.stderr or "")
    return proc.returncode, out


def _dirty_paths(root: Path) -> set[str]:
    """Unstaged + staged + untracked paths (current working tree vs HEAD)."""
    paths: set[str] = set()
    cmds: list[list[str]] = [
        ["git", "diff", "--name-only", "--diff-filter=ACMR"],
        ["git", "diff", "--name-only", "--cached", "--diff-filter=ACMR"],
        ["git", "ls-files", "--others", "--exclude-standard"],
    ]
    for cmd in cmds:
        code, out = _run(cmd, cwd=root)
        if code != 0:
            continue
        for line in out.splitlines():
            rel = line.strip().replace("\\", "/")
            if rel:
                paths.add(rel)
    return paths


def _parse_version(text: str, kind: str) -> str | None:
    if kind == "gradle":
        match = GRADLE_VERSION.search(text)
    else:
        match = PACKAGE_VERSION.search(text)
    return match.group(1) if match else None


def _version_at(root: Path, rel: str, kind: str, *, ref: str | None) -> str | None:
    if ref is None:
        path = root / rel
        if not path.is_file():
            return None
        return _parse_version(path.read_text(encoding="utf-8"), kind)
    code, out = _run(["git", "show", f"{ref}:{rel}"], cwd=root)
    if code != 0:
        return None
    return _parse_version(out, kind)


def _is_doc(rel: str) -> bool:
    lower = rel.lower()
    return lower.endswith(DOC_SUFFIXES)


def _ignored_path(rel: str) -> bool:
    lower = "/" + rel.lower().replace("\\", "/")
    if any(part in lower for part in IGNORE_PATH_PARTS):
        return True
    return lower.endswith(IGNORE_SUFFIXES)


def _module_code_changed(changed: set[str], module: str, version_rel: str) -> bool:
    prefix = f"{module}/"
    for rel in changed:
        if not rel.startswith(prefix):
            continue
        if rel == version_rel:
            continue
        if _is_doc(rel) or _ignored_path(rel):
            continue
        return True
    return False


def _find_violations(root: Path) -> list[str]:
    changed = _dirty_paths(root)
    if not changed:
        return []

    violations: list[str] = []
    for module, version_file, kind in MODULES:
        version_rel = f"{module}/{version_file}"
        if not _module_code_changed(changed, module, version_rel):
            continue
        current = _version_at(root, version_rel, kind, ref=None)
        previous = _version_at(root, version_rel, kind, ref="HEAD")
        if current is None:
            violations.append(f"{module}: не удалось прочитать версию из {version_file}")
            continue
        if previous is None:
            if version_rel not in changed:
                violations.append(
                    f"{module}: код изменён, но {version_file} не обновлён "
                    f"(текущая {current})"
                )
            continue
        if current == previous:
            violations.append(
                f"{module}: код изменён в working tree, версия всё ещё {current} — "
                f"подними MINOR в {version_file} (одна минорная версия на PR)"
            )
    return violations


def main() -> int:
    try:
        payload = json.load(sys.stdin)
    except json.JSONDecodeError:
        _emit({})
        return 0

    if not isinstance(payload, dict):
        _emit({})
        return 0

    if payload.get("status") and payload.get("status") != "completed":
        _emit({})
        return 0

    root = _workspace_root(payload)
    if not (root / ".git").exists() and not (root / ".git").is_file():
        _emit({})
        return 0

    try:
        violations = _find_violations(root)
    except Exception as exc:  # noqa: BLE001 — fail open on stop
        _emit(
            {
                "followup_message": (
                    f"Хук version-bump не смог проверить версии модулей: {exc}. "
                    "Проверь вручную: одна минорная версия на PR в build.gradle / package.json."
                )
            }
        )
        return 0

    if not violations:
        _emit({})
        return 0

    lines = "\n".join(f"- {item}" for item in violations)
    _emit(
        {
            "followup_message": (
                "Нужно поднять минорную версию модуля(ей) — в working tree есть код без bump:\n"
                f"{lines}\n"
                "Правило: одна минорная версия на PR "
                "(rfr-api/rfr-auth/rfr-e2e → build.gradle; rfr-gql-client → package.json). "
                "Документация (*.md) bump не требует. После bump ответь кратко, что готово."
            )
        }
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
