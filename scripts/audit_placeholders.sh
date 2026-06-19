#!/data/data/com.termux/files/usr/bin/bash

# Navigate to project root if script is run from scripts dir
cd "$(dirname "$0")/.." || exit 1

TARGET_DIR="app/src/main/java"

if [ ! -d "$TARGET_DIR" ]; then
    echo "Error: Directory $TARGET_DIR not found. Please run from the project root."
    exit 1
fi

echo "=========================================="
echo "         CODEBASE AUDIT REPORT            "
echo "=========================================="
echo ""

echo "--- 1. TODOs & FIXMEs ---"
# Using word boundaries and ignoring 'toDouble' false positives
grep -RniE "\b(TODO|FIXME)\b" "$TARGET_DIR" --include="*.kt" | grep -vi "toDouble"
echo ""

echo "--- 2. Placeholders & Stubs ---"
grep -RniE "\b(placeholder|stub|not implemented|coming soon)\b" "$TARGET_DIR" --include="*.kt"
echo ""

echo "--- 3. Fatal Unimplemented Calls ---"
grep -RniE "TODO\(|NotImplementedError" "$TARGET_DIR" --include="*.kt"
echo ""

echo "=========================================="
echo "              END OF REPORT               "
echo "=========================================="
