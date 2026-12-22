#!/bin/bash
# Puts out/ on a builds branch as its only commit, keeping other engines' files. GitHub takes files up to 100 MB,
# so a bigger page is cut in parts. Put it back together with:  cat NAME.html.part* > NAME.html
set -euo pipefail
branch="$1"; engine="$2"
work=$(mktemp -d)
git config --global user.name "github-actions"; git config --global user.email "github-actions@users.noreply.github.com"
url="https://x-access-token:${GITHUB_TOKEN}@github.com/${GITHUB_REPOSITORY}"
if git ls-remote --exit-code --heads "$url" "$branch" >/dev/null 2>&1; then git clone -q --depth 1 -b "$branch" "$url" "$work/b"; else mkdir "$work/b"; fi
mkdir -p "$work/b/$engine"; rm -rf "$work/b/$engine"/* "$work/b/.git"
for f in out/*; do
  n=$(basename "$f")
  if [ "$(stat -c %s "$f")" -gt 94371840 ]; then split -b 90M -d -a 2 "$f" "$work/b/$engine/$n.part"; else cp "$f" "$work/b/$engine/"; fi
done
(cd out && sha256sum *) > "$work/b/$engine/SHA256SUMS"
basename out/*.html > "$work/b/$engine/latest.txt"
cd "$work/b"; git init -q -b "$branch"; git add -A; git commit -q -m "Build of ${GITHUB_SHA::8} (run ${GITHUB_RUN_NUMBER})"
git push -q -f "$url" "$branch"
find . -path ./.git -prune -o -type f -print
