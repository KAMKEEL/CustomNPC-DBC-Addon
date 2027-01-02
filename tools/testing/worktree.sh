#!/bin/bash
# usage: worktree.sh <name> <branch> [<base>]   A test checkout beside the main one, ../npcdbc-<name>. The branch is made
# from <base> if it does not exist yet.
set -e
[ $# -ge 2 ] || { echo "usage: worktree.sh <name> <branch> [<base>]"; exit 1; }
main=$(git worktree list --porcelain | sed -n '1s/^worktree //p')
dir="$(dirname "$main")/npcdbc-$1"
if git show-ref -q --verify "refs/heads/$2"; then git worktree add "$dir" "$2"; else git worktree add -b "$2" "$dir" "${3:?the branch is new, give a base}"; fi
git -C "$dir" submodule update --init --recursive CustomNPC-Plus
# Older branches have no reference/.
[ -z "$(git -C "$dir" ls-files reference)" ] || git -C "$dir" submodule update --init reference/CrystalGUI reference/CrystalGraphics
touch "$dir/.test-checkout"
# The dedicated server tests need Minecraft's EULA. Only a file its owner already accepted on this computer is copied.
git worktree list --porcelain | sed -n 's/^worktree //p' | while read -r other; do
    if grep -qs '^eula=true' "$other/run/server/eula.txt"; then
        mkdir -p "$dir/run/server"; cp "$other/run/server/eula.txt" "$dir/run/server/"; break
    fi
done
# In a new checkout the first fixtures run hangs before our mod loads unless its classes are built beforehand.
(cd "$dir" && ./gradlew -Pfixtures=prepare fixturesClasses downgradeFixturesClasses) ||
    echo "The fixtures classes are not built: set JAVA_HOME, then run that Gradle line in $dir before the first test."
echo "Ready: $dir"
