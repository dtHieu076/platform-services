#!/usr/bin/env bash
set -euo pipefail

DIR="logs"
mkdir -p "$DIR"

# Gom tất cả vào 1 file tổng, đồng thời tách ra file riêng từng service
docker compose logs -f --no-color --timestamps --prefix 2>&1 \
  | tee "$DIR/all.txt" \
  | awk '
    {
      # dòng có dạng: "service-name  | nội dung..."
      # tách tên service trước dấu "|"
      if (match($0, /^[a-zA-Z0-9_-]+[[:space:]]*\|/)) {
        svc = substr($0, 1, RSTART + RLENGTH - 1)
        gsub(/[[:space:]|]/, "", svc)
        print $0 >> ("logs/" svc ".txt")
      } else {
        print $0 >> "logs/_unknown.txt"
      }
      # vẫn in ra terminal
      print $0
      fflush()
    }
  '