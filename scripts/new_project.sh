#!/usr/bin/env bash
# Replaces the template package (com.yourcompany.androidbase) with your package name
# in build files, namespaces, and Kotlin/XML source.
#
# Usage: ./scripts/new_project.sh com.yourcompany.yourapp
#
# After running, sync Gradle and optionally use Android Studio Refactor > Rename Package
# to align directory structure with the new package if needed.

set -e

OLD_PKG="com.yourcompany.androidbase"
NEW_PKG="${1:-}"

if [ -z "$NEW_PKG" ]; then
  echo "Usage: $0 <new.package.name>"
  echo "Example: $0 com.team.myapp"
  exit 1
fi

# Validate package format (allow only [a-z0-9.] and at least one dot)
if ! echo "$NEW_PKG" | grep -qE '^[a-z][a-z0-9]*(\.[a-z][a-z0-9]*)+$'; then
  echo "Error: Package name should be like com.example.app (lowercase, dots only)."
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$ROOT_DIR"

echo "Replacing package: $OLD_PKG -> $NEW_PKG"

# Replace in Gradle files
find . -type f \( -name "*.gradle.kts" -o -name "*.gradle" \) -not -path "./.git/*" | while read -r f; do
  if grep -q "$OLD_PKG" "$f" 2>/dev/null; then
    sed -i.bak "s|$OLD_PKG|$NEW_PKG|g" "$f" && rm -f "$f.bak"
    echo "  Updated: $f"
  fi
done

# Replace in Kotlin and XML source
find . -type f \( -name "*.kt" -o -name "*.xml" \) -not -path "./.git/*" -not -path "*/build/*" | while read -r f; do
  if grep -q "$OLD_PKG" "$f" 2>/dev/null; then
    sed -i.bak "s|$OLD_PKG|$NEW_PKG|g" "$f" && rm -f "$f.bak"
    echo "  Updated: $f"
  fi
done

# Replace in ProGuard rules
if [ -f "app/proguard-rules.pro" ] && grep -q "$OLD_PKG" "app/proguard-rules.pro" 2>/dev/null; then
  sed -i.bak "s|$OLD_PKG|$NEW_PKG|g" "app/proguard-rules.pro" && rm -f "app/proguard-rules.pro.bak"
  echo "  Updated: app/proguard-rules.pro"
fi

echo "Package replacement done."
echo ""
echo "Next steps:"
echo "  1. Sync Gradle in Android Studio."
echo "  2. If your package path changed (e.g. com.team.myapp), refactor package names"
echo "     so that source directories match: use Refactor > Rename Package on each module."
echo "  3. Update config/config.properties and add your signing keystore for release builds."
