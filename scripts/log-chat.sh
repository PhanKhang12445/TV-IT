#!/bin/sh
if [ "$#" -eq 0 ]; then
  echo "Usage: $0 'Your chat text here'"
  exit 1
fi
root=$(cd "$(dirname "$0")/.." && pwd)
history_file="$root/CHAT_HISTORY.md"
timestamp=$(date +"%Y-%m-%d %H:%M:%S")

printf "\n## [%s] Chat entry\n%s\n" "$timestamp" "$*" >> "$history_file"
