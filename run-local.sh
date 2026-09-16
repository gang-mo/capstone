#!/usr/bin/env bash
set -euo pipefail

if [[ ! -f .env ]]; then
  echo ".env 파일이 없습니다. .env.example을 복사한 뒤 OPENAI_API_KEY를 입력하세요." >&2
  exit 1
fi

while IFS='=' read -r raw_key raw_value || [[ -n "${raw_key:-}" ]]; do
  key="${raw_key//[[:space:]]/}"
  [[ -z "$key" || "$key" == \#* ]] && continue

  case "$key" in
    OPENAI_ENABLED|OPENAI_API_KEY|OPENAI_MODEL|OPENAI_BASE_URL|OPENAI_TIMEOUT_SECONDS|DB_URL|DB_USERNAME|DB_PASSWORD)
      value="${raw_value#"${raw_value%%[![:space:]]*}"}"
      value="${value%"${value##*[![:space:]]}"}"
      value="${value%\$'\r'}"
      if [[ "$value" == \"*\" && "$value" == *\" ]]; then
        value="${value:1:${#value}-2}"
      elif [[ "$value" == \'*\' && "$value" == *\' ]]; then
        value="${value:1:${#value}-2}"
      fi
      export "$key=$value"
      ;;
    *)
      echo ".env에 허용되지 않은 설정명이 있습니다: $key" >&2
      exit 1
      ;;
  esac
done < .env

if [[ "${OPENAI_ENABLED:-false}" == "true" && -z "${OPENAI_API_KEY:-}" ]]; then
  echo ".env의 OPENAI_API_KEY가 비어 있습니다." >&2
  exit 1
fi

if [[ -n "${OPENAI_API_KEY:-}" && ! "$OPENAI_API_KEY" =~ ^sk-[A-Za-z0-9_-]+$ ]]; then
  echo ".env의 OPENAI_API_KEY 형식이 올바르지 않습니다. 키 앞뒤 공백과 역슬래시를 확인하세요." >&2
  exit 1
fi

exec bash gradlew bootRun
