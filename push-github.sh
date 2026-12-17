#!/bin/bash
# First publication of this workspace. Existing remote files are preserved.
set -euo pipefail
cd "$(dirname "$0")"
repo=sucxay/sportzzz
url="https://github.com/$repo.git"
if ! gh auth status --hostname github.com >/dev/null 2>&1; then
  gh auth login --hostname github.com --git-protocol https --web --scopes workflow
fi
gitgh() {
  git -c credential.helper= -c 'credential.helper=!gh auth git-credential' "$@"
}
if git remote get-url origin >/dev/null 2>&1; then
  case "$(git remote get-url origin)" in
    "$url"|"https://github.com/$repo"|"git@github.com:$repo.git") ;;
    *) echo "Existing origin differs from $url. Stopping."; exit 1 ;;
  esac
else
  git remote add origin "$url"
fi
branch=$(gh repo view "$repo" --json defaultBranchRef --jq '.defaultBranchRef.name // "main"')
gitgh fetch origin
if ! git rev-parse --verify HEAD >/dev/null 2>&1; then
  git add -- README.md .github/workflows/sportzzz.yml sportzzz push-github.sh
  git diff --cached --check
  git commit -m "Build Sportzzz Android MVP, Rust API and test APK workflow"
fi
if git show-ref --verify --quiet "refs/remotes/origin/$branch"; then
  if ! git merge-base --is-ancestor "origin/$branch" HEAD; then
    git merge --allow-unrelated-histories --no-edit "origin/$branch"
  fi
fi
gitgh push -u origin "HEAD:refs/heads/$branch"
echo "Pushed https://github.com/$repo/commit/$(git rev-parse HEAD)"
if [[ "${1:-}" == "--prerelease" ]]; then
  tag=v0.1.0-alpha.1
  git tag "$tag"
  gitgh push origin "refs/tags/$tag"
  echo "Watch https://github.com/$repo/actions for the Android and Rust checks."
  echo "After they pass: https://github.com/$repo/releases/download/$tag/Sportzzz.apk"
fi
