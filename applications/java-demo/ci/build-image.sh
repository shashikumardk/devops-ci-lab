#!/usr/bin/env bash
# Run on the Mac: bash applications/java-demo/ci/build-image.sh /path/to/approved.jar devops-ci-calculator:1.0.0-build13
set -euo pipefail
if [[ $# -ne 2 || ! -s "$1" || "$1" != *.jar ]]; then
  echo "Usage: $0 /path/to/approved.jar image:tag" >&2
  exit 2
fi
app_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
context="$(mktemp -d)"
trap 'rm -rf "$context"' EXIT
cp "$1" "$context/app.jar"
docker build -f "$app_dir/Dockerfile.artifact" -t "$2" "$context"
