#!/usr/bin/env bash
cd "$(dirname "$0")"
if [ -f logs/pids ]; then
  while read -r pid; do kill "$pid" 2>/dev/null && echo "已停止 $pid"; done < logs/pids
  rm -f logs/pids
else
  echo "没有找到 logs/pids"
fi
