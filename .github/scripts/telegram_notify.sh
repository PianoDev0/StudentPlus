#!/usr/bin/env bash
set -uo pipefail

# Professional English Telegram CI notifier for Student+ Native.
# Modes:
#   start <percent> <stage>
#   update <percent> <stage>
#   complete <apk_path>
#   fail <status_label> <percent> <stage>
#   release <apk_path>
#
# Required env:
#   TELEGRAM_BOT_TOKEN, TELEGRAM_CHAT_ID
# Optional env:
#   TG_MSG_ID_FILE (default: /tmp/tg_msg_id)
#   TG_START_TS_FILE (default: /tmp/tg_start_ts)
#   VERSION, SHORT_SHA, COMMIT_MSG, BRANCH, RUN_URL, RELEASE_URL, REPO_NAME

MODE="${1:-}"
TOKEN="${TELEGRAM_BOT_TOKEN:-}"
CHAT_ID="${TELEGRAM_CHAT_ID:-}"
MSG_ID_FILE="${TG_MSG_ID_FILE:-/tmp/tg_msg_id}"
START_TS_FILE="${TG_START_TS_FILE:-/tmp/tg_start_ts}"

if [ -z "$TOKEN" ] || [ -z "$CHAT_ID" ]; then
  exit 0
fi

API_BASE="https://api.telegram.org/bot${TOKEN}"

escape_html() {
  printf '%s' "$1" | sed -e 's/&/\&amp;/g' -e 's/</\&lt;/g' -e 's/>/\&gt;/g'
}

progress_bar() {
  local pct="${1:-0}"
  if [ "$pct" -lt 0 ] 2>/dev/null; then pct=0; fi
  if [ "$pct" -gt 100 ] 2>/dev/null; then pct=100; fi
  local filled=$(( (pct * 10 + 50) / 100 ))
  if [ "$filled" -gt 10 ]; then filled=10; fi
  local empty=$(( 10 - filled ))
  local bar=""
  local i
  for ((i = 0; i < filled; i++)); do bar+="█"; done
  for ((i = 0; i < empty; i++)); do bar+="░"; done
  printf '%s' "$bar"
}

format_elapsed() {
  if [ ! -f "$START_TS_FILE" ]; then
    printf '0s'
    return
  fi
  local start_ts now_ts diff mins secs
  start_ts=$(cat "$START_TS_FILE" 2>/dev/null || date +%s)
  now_ts=$(date +%s)
  diff=$(( now_ts - start_ts ))
  if [ "$diff" -lt 0 ]; then diff=0; fi
  mins=$(( diff / 60 ))
  secs=$(( diff % 60 ))
  if [ "$mins" -gt 0 ]; then
    printf '%dm %02ds' "$mins" "$secs"
  else
    printf '%ds' "$secs"
  fi
}

format_size() {
  local file="$1"
  if [ ! -f "$file" ]; then
    printf ''
    return
  fi
  local bytes
  bytes=$(stat -c%s "$file" 2>/dev/null || wc -c < "$file")
  awk -v b="$bytes" 'BEGIN {
    if (b >= 1048576) printf "%.1f MB", b / 1048576;
    else if (b >= 1024) printf "%.0f KB", b / 1024;
    else printf "%d B", b;
  }'
}

SAFE_VERSION=$(escape_html "${VERSION:-unknown}")
SAFE_SHA=$(escape_html "${SHORT_SHA:-unknown}")
SAFE_BRANCH=$(escape_html "${BRANCH:-main}")
SAFE_COMMIT=$(escape_html "${COMMIT_MSG:-}")
SAFE_REPO=$(escape_html "${REPO_NAME:-StudentPlus}")
RUN_LINK="${RUN_URL:-}"
REL_LINK="${RELEASE_URL:-}"

build_status_text() {
  local header="$1"
  local pct="$2"
  local stage="$3"
  local extra="${4:-}"
  local bar elapsed
  bar=$(progress_bar "$pct")
  elapsed=$(format_elapsed)

  local msg
  msg="${header}
<b>${SAFE_REPO}</b> · <code>${SAFE_VERSION}</code> (<code>${SAFE_BRANCH}</code>)

<code>[${bar}] ${pct}%</code>
<b>Stage:</b> $(escape_html "$stage")
<b>Elapsed:</b> <code>${elapsed}</code>
<b>Commit:</b> <code>${SAFE_SHA}</code> — ${SAFE_COMMIT}"

  if [ -n "$extra" ]; then
    msg="${msg}
${extra}"
  fi
  if [ -n "$RUN_LINK" ]; then
    msg="${msg}

<a href=\"${RUN_LINK}\">View workflow run</a>"
  fi
  printf '%s' "$msg"
}

send_message() {
  local text="$1"
  local resp msg_id
  resp=$(curl -fsS -m 15 -X POST "${API_BASE}/sendMessage" \
    -d "chat_id=${CHAT_ID}" \
    -d "parse_mode=HTML" \
    -d "disable_web_page_preview=true" \
    --data-urlencode "text=${text}" 2>/dev/null || true)
  if [ -n "$resp" ]; then
    msg_id=$(printf '%s' "$resp" | jq -r '.result.message_id // empty' 2>/dev/null || true)
    if [ -n "$msg_id" ]; then
      printf '%s' "$msg_id" > "$MSG_ID_FILE"
    fi
  fi
}

edit_message() {
  local text="$1"
  local msg_id=""
  if [ -f "$MSG_ID_FILE" ]; then
    msg_id=$(cat "$MSG_ID_FILE" 2>/dev/null || true)
  fi
  if [ -z "$msg_id" ]; then
    send_message "$text"
    return
  fi
  if ! curl -fsS -m 15 -X POST "${API_BASE}/editMessageText" \
    -d "chat_id=${CHAT_ID}" \
    -d "message_id=${msg_id}" \
    -d "parse_mode=HTML" \
    -d "disable_web_page_preview=true" \
    --data-urlencode "text=${text}" >/dev/null 2>&1; then
    echo "WARN: Telegram editMessageText failed (non-fatal)"
  fi
}

send_apk() {
  local apk_path="$1"
  local caption="$2"
  local reply_id=""
  if [ -f "$MSG_ID_FILE" ]; then
    reply_id=$(cat "$MSG_ID_FILE" 2>/dev/null || true)
  fi

  local -a extra_args=()
  if [ -n "$reply_id" ]; then
    extra_args+=(-F "reply_to_message_id=${reply_id}" -F "allow_sending_without_reply=true")
  fi

  if [ -n "$apk_path" ] && [ -f "$apk_path" ]; then
    curl -fsS -m 120 -X POST "${API_BASE}/sendDocument" \
      -F "chat_id=${CHAT_ID}" \
      -F "document=@${apk_path}" \
      -F "parse_mode=HTML" \
      -F "caption=${caption}" \
      "${extra_args[@]}" >/dev/null 2>&1 \
      || echo "WARN: Telegram sendDocument failed (non-fatal)"
  else
    send_message "$caption"
  fi
}

case "$MODE" in
  start)
    date +%s > "$START_TS_FILE"
    PCT="${2:-5}"
    STAGE="${3:-Initializing CI pipeline}"
    TEXT=$(build_status_text "🛠 <b>CI Build In Progress</b>" "$PCT" "$STAGE")
    send_message "$TEXT"
    ;;
  update)
    PCT="${2:-0}"
    STAGE="${3:-Working}"
    TEXT=$(build_status_text "🛠 <b>CI Build In Progress</b>" "$PCT" "$STAGE")
    edit_message "$TEXT"
    ;;
  complete)
    APK_PATH="${2:-}"
    APK_SIZE=$(format_size "$APK_PATH")
    EXTRA=""
    if [ -n "$APK_PATH" ] && [ -f "$APK_PATH" ]; then
      APK_NAME=$(escape_html "$(basename "$APK_PATH")")
      EXTRA="<b>Artifact:</b> <code>${APK_NAME}</code>${APK_SIZE:+ (${APK_SIZE})}"
    fi
    TEXT=$(build_status_text "✅ <b>CI Build Succeeded</b>" 100 "Completed — signed artifact ready" "$EXTRA")
    edit_message "$TEXT"

    if [ -n "$APK_PATH" ] && [ -f "$APK_PATH" ]; then
      DOC_CAPTION="📦 <b>${SAFE_REPO} CI Build</b> · <code>${SAFE_VERSION}</code> (<code>${SAFE_SHA}</code>)
${SAFE_COMMIT}
${RUN_LINK:+<a href=\"${RUN_LINK}\">Workflow run</a>}"
      send_apk "$APK_PATH" "$DOC_CAPTION"
    fi
    ;;
  fail)
    STATUS_LABEL="${2:-Failed}"
    PCT="${3:-0}"
    STAGE="${4:-Pipeline terminated}"
    ICON="❌"
    if [ "$STATUS_LABEL" = "Cancelled" ]; then
      ICON="⚠️"
    fi
    TEXT=$(build_status_text "${ICON} <b>CI Build ${STATUS_LABEL}</b>" "$PCT" "$STAGE")
    edit_message "$TEXT"
    ;;
  release)
    APK_PATH="${2:-}"
    APK_SIZE=$(format_size "$APK_PATH")
    CAPTION="🚀 <b>${SAFE_REPO} ${SAFE_VERSION} Released</b>

<b>Commit:</b> <code>${SAFE_SHA}</code> — ${SAFE_COMMIT}"
    if [ -n "$APK_SIZE" ]; then
      CAPTION="${CAPTION}
<b>Package Size:</b> <code>${APK_SIZE}</code>"
    fi
    if [ -n "$REL_LINK" ]; then
      CAPTION="${CAPTION}

<a href=\"${REL_LINK}\">View Release ${SAFE_VERSION}</a>"
    fi
    if [ -n "$APK_PATH" ] && [ -f "$APK_PATH" ]; then
      if ! curl -fsS -m 120 -X POST "${API_BASE}/sendDocument" \
        -F "chat_id=${CHAT_ID}" \
        -F "document=@${APK_PATH}" \
        -F "parse_mode=HTML" \
        -F "caption=${CAPTION}" >/dev/null 2>&1; then
        send_message "$CAPTION"
      fi
    else
      send_message "$CAPTION"
    fi
    ;;
  *)
    echo "Usage: $0 {start|update|complete|fail|release} ..." >&2
    exit 1
    ;;
esac
