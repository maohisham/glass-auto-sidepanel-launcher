#!/usr/bin/env bash
# Decides whether a push to main should become a release and, if so, prepares it:
# bumps versionName (patch) and versionCode in headunit/build.gradle and writes
# docs/release-notes/<version>.md unless that file is already there.
#
# Used by .github/workflows/auto-release.yml. Writes RELEASE=true|false, VERSION
# and REASON to $GITHUB_OUTPUT. It edits files but never commits or pushes.
#
# Rules:
#   - The PR merged into this commit has the "no-release" label  -> no release.
#   - The commit has no merged PR (a direct push)                -> no release,
#     unless FORCE=true (the workflow's manual "Run workflow" button).
#   - Nothing outside docs/, .github/, *.md and LICENSE changed since the last
#     release tag                                                 -> no release.
#   - If the tag for the current versionName already exists, the patch number is
#     bumped (0.10.4 -> 0.10.5) and versionCode goes up by one. If it doesn't
#     (someone bumped the version by hand in the PR, say to 0.11.0), that version
#     is released as it is.
#   - If docs/release-notes/<version>.md already exists it is used as written.
#     Otherwise it is built from the PRs merged since the last release: each PR's
#     "## Release notes" section if it has one, else its title.
#
# Needs: git history with tags, gh (GH_TOKEN), jq. Env: GITHUB_REPOSITORY,
# SHA (the pushed commit), FORCE (optional), DRY_RUN=1 to print instead of edit.
set -euo pipefail

GRADLE=headunit/build.gradle
REPO="${GITHUB_REPOSITORY:?}"
SHA="${SHA:-$(git rev-parse HEAD)}"
OUT="${GITHUB_OUTPUT:-/dev/stdout}"

stop() {
  echo "No release: $1"
  { echo "RELEASE=false"; echo "REASON=$1"; } >> "$OUT"
  exit 0
}

# 1. The PR behind this commit.
PR_JSON=$(gh api "repos/$REPO/commits/$SHA/pulls" \
  --jq '[.[] | select(.merged_at != null)] | first // empty')
if [ -n "$PR_JSON" ]; then
  PR_NUMBER=$(jq -r .number <<<"$PR_JSON")
  echo "Commit $SHA comes from PR #$PR_NUMBER: $(jq -r .title <<<"$PR_JSON")"
  if jq -e '[.labels[].name] | index("no-release")' <<<"$PR_JSON" >/dev/null; then
    stop "PR #$PR_NUMBER has the no-release label"
  fi
elif [ "${FORCE:-false}" != "true" ]; then
  stop "commit $SHA was pushed directly, not merged from a PR (run the workflow by hand to release anyway)"
fi

# 2. Versions.
CUR_NAME=$(sed -n "s/^ *versionName '\(.*\)'.*/\1/p" "$GRADLE")
CUR_CODE=$(sed -n 's/^ *versionCode \([0-9]*\).*/\1/p' "$GRADLE")
CUR="${CUR_NAME%-headunit}"
[[ "$CUR" =~ ^[0-9]+\.[0-9]+(\.[0-9]+)?$ ]] || { echo "::error::Can't read versionName '$CUR_NAME' in $GRADLE"; exit 1; }
[[ "$CUR_CODE" =~ ^[0-9]+$ ]] || { echo "::error::Can't read versionCode in $GRADLE"; exit 1; }

if git rev-parse -q --verify "refs/tags/v$CUR" >/dev/null; then
  BASE="v$CUR"
  IFS=. read -r MAJ MIN PAT <<<"$CUR"
  VERSION="$MAJ.$MIN.$(( ${PAT:-0} + 1 ))"
  CODE=$(( CUR_CODE + 1 ))
  BUMP=true
else
  # The version was bumped by hand and not released yet: release it as it is.
  BASE=$(git tag --list 'v[0-9]*' --sort=-v:refname --merged "$SHA" | sed -n 1p)
  [ -n "$BASE" ] || { echo "::error::No earlier release tag found."; exit 1; }
  VERSION="$CUR"
  CODE="$CUR_CODE"
  BUMP=false
fi
echo "Last release $BASE, next $VERSION (versionCode $CODE)"
if git rev-parse -q --verify "refs/tags/v$VERSION" >/dev/null; then
  echo "::error::Tag v$VERSION already exists. Bump the version in $GRADLE by hand."
  exit 1
fi

# 3. Anything worth releasing since the last tag?
CHANGED=$(git diff --name-only "$BASE" "$SHA" \
  | grep -Ev '^(docs/|\.github/)|\.md$|^LICENSE' || true)
if [ -z "$CHANGED" ] && [ "$BUMP" = true ]; then
  stop "only docs, .md files or .github changed since $BASE"
fi

# 4. Release notes.
NOTES="docs/release-notes/$VERSION.md"
if [ -s "$NOTES" ]; then
  echo "Using the release notes already in $NOTES"
  NEW_NOTES=""
else
  # Every PR merged between the last tag and this commit, oldest first.
  PRS=""
  for c in $(git rev-list --reverse "$BASE..$SHA"); do
    PRS+=$(gh api "repos/$REPO/commits/$c/pulls" \
      --jq '.[] | select(.merged_at != null) | .number')$'\n'
  done
  PRS=$(awk 'NF && !seen[$0]++' <<<"$PRS")
  BODY=""
  for n in $PRS; do
    P=$(gh api "repos/$REPO/pulls/$n")
    # The "## Release notes" section, up to the next heading or --- rule.
    SECTION=$(jq -r '.body // ""' <<<"$P" | tr -d '\r' | awk '
      /^##[ \t]+[Rr]elease notes[ \t]*$/ { on = 1; next }
      on && (/^#{1,2}[ \t]/ || /^---[ \t]*$/) { exit }
      on { print }' | sed -e '/./,$!d' | sed -e ':a' -e '/^\n*$/{$d;N;ba' -e '}')
    if [ -n "$SECTION" ]; then
      BODY+="$SECTION"$'\n\n'
    else
      BODY+="- $(jq -r .title <<<"$P")"$'\n'
    fi
  done
  [ -n "$BODY" ] || BODY="- Small fixes."$'\n'
  NEW_NOTES=$(printf '## What'"'"'s new\n\n%s\nInstalls over %s and keeps your settings, pins and history.\n' \
    "$BODY" "${BASE#v}")
fi

if [ "${DRY_RUN:-}" = 1 ]; then
  echo "--- would set versionName '$VERSION-headunit', versionCode $CODE"
  [ -z "$NEW_NOTES" ] || { echo "--- would write $NOTES:"; echo "$NEW_NOTES"; }
else
  if [ "$BUMP" = true ]; then
    sed -i -e "s/^\( *versionName '\)[^']*'/\1$VERSION-headunit'/" \
           -e "s/^\( *versionCode \)[0-9]*/\1$CODE/" "$GRADLE"
    if ! grep -q "versionName '$VERSION-headunit'" "$GRADLE" || ! grep -q "versionCode $CODE\b" "$GRADLE"; then
      echo "::error::Bumping $GRADLE failed"; exit 1
    fi
  fi
  [ -z "$NEW_NOTES" ] || printf '%s\n' "$NEW_NOTES" > "$NOTES"
fi
{ echo "RELEASE=true"; echo "VERSION=$VERSION"; echo "REASON=release $VERSION"; } >> "$OUT"
