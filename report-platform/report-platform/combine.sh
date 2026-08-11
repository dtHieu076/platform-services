#!/bin/bash

OUTPUT_FILE="prompt-context.txt"
JAVA_DIR="platform-core/src/main/java"
RES_DIR="platform-core/src/main/resources"

# Skip regeneration if nothing changed since last run
if [ -f "$OUTPUT_FILE" ]; then
    CHANGED=$(find "$JAVA_DIR" "$RES_DIR" -type f -newer "$OUTPUT_FILE" 2>/dev/null | head -1)
    if [ -z "$CHANGED" ]; then
        echo "✅ No changes detected, reusing $OUTPUT_FILE"
        exit 0
    fi
fi

TMP1=$(mktemp) TMP2=$(mktemp) TMP3=$(mktemp) TMP4=$(mktemp)

CORES=$(nproc)
HALF=$(( CORES / 2 > 0 ? CORES / 2 : 1 ))

# Reusable filter: prefix "--file " before each rg heading (file path) line
PREFIX_AWK='
  BEGIN { new_block = 1 }
  /^$/ { print; new_block = 1; next }
  { if (new_block) { print "--file " $0; new_block = 0 } else print }
'

echo -n "⏳ Đang xử lý..."

(
    ( echo -e "\n--- Java Source Tree ---" > "$TMP1"; [ -d "$JAVA_DIR" ] && tree "$JAVA_DIR" -I ".*" --noreport >> "$TMP1" ) &

    ( echo -e "\n--- Resources Tree ---" > "$TMP2"; [ -d "$RES_DIR" ] && tree "$RES_DIR" -I ".*" --noreport >> "$TMP2" ) &

    (
        echo -e "\n================ RESOURCE FILES ================" > "$TMP3"
        if [ -d "$RES_DIR" ]; then
            rg --threads="$HALF" --heading --no-line-number -v -e "^\s*$" "$RES_DIR" \
              | awk "$PREFIX_AWK" >> "$TMP3"
        fi
    ) &

    (
        echo -e "\n================ JAVA SOURCE CODE ================" > "$TMP4"
        if [ -d "$JAVA_DIR" ]; then
            rg --threads="$HALF" --heading --no-line-number -g "*.java" -v -e "^\s*$" "$JAVA_DIR" \
              | awk "$PREFIX_AWK" >> "$TMP4"
        fi
    ) &

    wait
)

cat "$TMP1" "$TMP2" "$TMP3" "$TMP4" > "$OUTPUT_FILE"
rm -f "$TMP1" "$TMP2" "$TMP3" "$TMP4"

echo -e "\r✅ Xong! Kết quả trong: $OUTPUT_FILE"