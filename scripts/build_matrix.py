#!/usr/bin/env python3
"""Build selected Fabric targets serially, sharing the local Loom/Gradle cache."""
from argparse import ArgumentParser
from pathlib import Path
import os
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
TARGETS = ROOT / "gradle" / "targets.properties"

# Exercise the Java, mappings, widget, input, HUD and loader boundaries in PRs.
SMOKE = (
    "1.0", "1.2.5", "1.6.4", "1.7.2", "1.7.10", "1.8.9", "1.13.2",
    "1.14", "1.14.1", "1.14.3", "1.14.4", "1.16", "1.16.5", "1.17",
    "1.19.3", "1.19.4", "1.20.1", "1.20.4", "1.21.1", "1.21.9", "1.21.11",
    "26.1", "26.2", "26.3", "26.4.1",
)


def versions():
    lines = TARGETS.read_text(encoding="utf-8").splitlines()
    items = [line.split("=", 1)[0] for line in lines if line and not line.startswith("#")]
    if len(set(items)) != len(items):
        raise ValueError("Duplicate Minecraft version in gradle/targets.properties")
    return items


def main():
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("versions", nargs="*", help="Minecraft versions (default: all declared targets)")
    parser.add_argument("--smoke", action="store_true", help="only test API boundaries")
    parser.add_argument("--shard", help="build one subset, e.g. 1/5")
    parser.add_argument("--list", action="store_true", help="print the selected targets and exit")
    args = parser.parse_args()
    targets = versions()
    if args.smoke and args.versions:
        parser.error("choose either --smoke or an explicit list")
    selected = SMOKE if args.smoke else args.versions or targets
    if set(selected) - set(targets):
        parser.error(f"unknown Minecraft versions: {sorted(set(selected) - set(targets))}")
    if args.shard:
        try:
            position, count = map(int, args.shard.split("/"))
        except ValueError:
            parser.error("--shard expects a/b")
        if not 1 <= position <= count <= len(selected):
            parser.error("invalid shard range")
        selected = selected[position - 1::count]
    if args.list:
        print("\n".join(selected))
        return 0

    wrapper = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    failed = []
    for i, target in enumerate(selected, 1):
        print(f"[{i}/{len(selected)}] Minecraft {target}", flush=True)
        command = [str(wrapper), "build", f"-Pminecraft_version={target}", "--stacktrace"]
        if subprocess.run(command, cwd=ROOT).returncode:
            failed.append(target)
    if failed:
        print("Failed targets: " + ", ".join(failed), file=sys.stderr)
        return 1
    print(f"Verified {len(selected)} Minecraft targets.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
