OUTPUT_FILE="prompt-context.txt"
> "$OUTPUT_FILE"

JAVA_DIR="platform-core\src\main\java"
RES_DIR="platform-core\src\main\resources"

JAVA_DIR_BASH="platform-core/src/main/java"
RES_DIR_BASH="platform-core/src/main/resources"

# In cây thư mục
echo -e "\n--- Java Source Tree ---" >> "$OUTPUT_FILE"
cmd.exe /c "tree $JAVA_DIR /F /A" >> "$OUTPUT_FILE"

echo -e "\n--- Resources Tree ---" >> "$OUTPUT_FILE"
cmd.exe /c "tree $RES_DIR /F /A" >> "$OUTPUT_FILE"

# Duyệt tất cả các file trong resources (properties, yml, sql, snippet,...)
echo "RESOURCE FILES (CONFIG & SQL MIGRATIONS)" >> "$OUTPUT_FILE"
if [ -d "$RES_DIR_BASH" ]; then
  find "$RES_DIR_BASH" -type f | while read -r file; do
    echo -e "\n--- File: $file ---" >> "$OUTPUT_FILE"
    grep -v -E "^\s*$" "$file" >> "$OUTPUT_FILE"
  done
fi

# Duyệt file .java
echo "JAVA SOURCE CODE (NO IMPORTS)" >> "$OUTPUT_FILE"
if [ -d "$JAVA_DIR_BASH" ]; then
  find "$JAVA_DIR_BASH" -type f -name "*.java" | while read -r file; do
    echo -e "\n--- File: $file ---" >> "$OUTPUT_FILE"
    grep -v -E "^\s*import " "$file" | grep -v -E "^\s*$" >> "$OUTPUT_FILE"
  done
fi

echo "✅ Đã gộp cấu trúc & code (Java + Resources) thành công vào: $OUTPUT_FILE"