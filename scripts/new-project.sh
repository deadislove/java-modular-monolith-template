#!/usr/bin/env bash
# Scaffolds a new project from this Modular Monolith template.
#
# Copies this repo (minus specs/, .git, build output) to a new directory,
# then renames the base Java package, Maven artifactId, Spring Boot
# application class, and default database name to match the new project.
set -euo pipefail

usage() {
  cat <<'EOF'
Usage: scripts/new-project.sh <target-dir> <new-package> <new-artifact-id> [--dry-run]

Arguments:
  target-dir        Path to create the new project at (must not already exist)
  new-package       Dotted base Java package, e.g. com.acme.inventory
  new-artifact-id    Kebab-case Maven artifactId / project name, e.g. inventory-service

Options:
  --dry-run         Print the planned changes without creating anything
  -h, --help        Show this help

Example:
  scripts/new-project.sh ../inventory-service com.acme.inventory inventory-service
EOF
}

if [[ $# -lt 1 ]] || [[ "$1" == "-h" || "$1" == "--help" ]]; then
  usage
  exit 0
fi

if [[ $# -lt 3 ]]; then
  echo "error: missing arguments" >&2
  usage
  exit 1
fi

TARGET_DIR="$1"
NEW_PACKAGE="$2"
NEW_ARTIFACT="$3"
DRY_RUN=false
if [[ "${4:-}" == "--dry-run" ]]; then
  DRY_RUN=true
fi

if [[ ! "$NEW_PACKAGE" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]]; then
  echo "error: new-package must be a dotted lowercase package, e.g. com.acme.inventory (got: $NEW_PACKAGE)" >&2
  exit 1
fi

if [[ ! "$NEW_ARTIFACT" =~ ^[a-z][a-z0-9-]*$ ]]; then
  echo "error: new-artifact-id must be kebab-case, e.g. inventory-service (got: $NEW_ARTIFACT)" >&2
  exit 1
fi

if [[ -e "$TARGET_DIR" ]]; then
  echo "error: target directory already exists: $TARGET_DIR" >&2
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

OLD_PACKAGE="com.davidskyspace.modularmonolith"
OLD_GROUP_ID="com.davidskyspace"
OLD_ARTIFACT="java-modular-monolith-template"
OLD_PKG_PATH="com/davidskyspace/modularmonolith"
NEW_PKG_PATH="$(tr '.' '/' <<<"$NEW_PACKAGE")"

# PascalCase class prefix from the kebab-case artifact id, e.g.
# inventory-service -> InventoryService
PREFIX=""
IFS='-' read -ra PARTS <<<"$NEW_ARTIFACT"
for part in "${PARTS[@]}"; do
  PREFIX+="$(tr '[:lower:]' '[:upper:]' <<<"${part:0:1}")${part:1}"
done

# Default DB/schema name derived from the artifact id, e.g. inventory-service -> inventoryservice
NEW_DB_NAME="$(tr -cd '[:alnum:]' <<<"$NEW_ARTIFACT" | tr '[:upper:]' '[:lower:]')"

echo "Source template : $REPO_ROOT"
echo "Target project  : $TARGET_DIR"
echo "New package     : $NEW_PACKAGE"
echo "New artifact id : $NEW_ARTIFACT"
echo "New app class   : ${PREFIX}Application"
echo "New DB name     : $NEW_DB_NAME"

if [[ "$DRY_RUN" == true ]]; then
  echo
  echo "(dry run — nothing was created)"
  exit 0
fi

mkdir -p "$(dirname "$TARGET_DIR")"
rsync -a \
  --exclude '.git' \
  --exclude 'target' \
  --exclude 'logs' \
  --exclude 'specs' \
  --exclude '.claude' \
  --exclude '.DS_Store' \
  --exclude 'scripts' \
  --exclude 'archetype' \
  "$REPO_ROOT/" "$TARGET_DIR/"

# Move the Java package directories to their new path.
for base in src/main/java src/test/java; do
  OLD_DIR="$TARGET_DIR/$base/$OLD_PKG_PATH"
  NEW_DIR="$TARGET_DIR/$base/$NEW_PKG_PATH"
  if [[ -d "$OLD_DIR" ]]; then
    mkdir -p "$(dirname "$NEW_DIR")"
    mv "$OLD_DIR" "$NEW_DIR"
    rmdir -p "$(dirname "$OLD_DIR")" 2>/dev/null || true
  fi
done

# Rename the application class and its test to match the new artifact id.
MAIN_APP="$TARGET_DIR/src/main/java/$NEW_PKG_PATH/ModularMonolithApplication.java"
if [[ -f "$MAIN_APP" ]]; then
  mv "$MAIN_APP" "$TARGET_DIR/src/main/java/$NEW_PKG_PATH/${PREFIX}Application.java"
fi
TEST_APP="$TARGET_DIR/src/test/java/$NEW_PKG_PATH/ModularMonolithApplicationTests.java"
if [[ -f "$TEST_APP" ]]; then
  mv "$TEST_APP" "$TARGET_DIR/src/test/java/$NEW_PKG_PATH/${PREFIX}ApplicationTests.java"
fi

# Rewrite remaining references across the copied tree. Order matters:
# the dotted package must go first so the trailing ".ModularMonolithApplication"
# left behind is exactly what the class-name rule below consumes next.
# Literal substring replace (search is quoted, so regex metacharacters in it
# — e.g. the dots in a package name — are matched literally).
replace_literal() {
  local search="$1" replace="$2"
  find "$TARGET_DIR" -type f -not -path '*/.git/*' -print0 |
    xargs -0 perl -pi -e "s/\Q${search}\E/${replace}/g"
}

# Regex replace: search is used as-is, so it can contain \b word boundaries etc.
replace_regex() {
  local pattern="$1" replace="$2"
  find "$TARGET_DIR" -type f -not -path '*/.git/*' -print0 |
    xargs -0 perl -pi -e "s/${pattern}/${replace}/g"
}

replace_literal "$OLD_PACKAGE" "$NEW_PACKAGE"
replace_literal "$OLD_GROUP_ID" "$NEW_PACKAGE"
replace_literal "$OLD_ARTIFACT" "$NEW_ARTIFACT"
replace_literal "ModularMonolithApplication" "${PREFIX}Application"
replace_regex '\bmodularmonolith\b' "$NEW_DB_NAME"

echo
echo "Created $TARGET_DIR"
echo "Next steps:"
echo "  cd $TARGET_DIR"
echo "  mvn verify"
