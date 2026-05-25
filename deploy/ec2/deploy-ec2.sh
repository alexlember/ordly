#!/usr/bin/env bash
set -euo pipefail

if [ "$#" -lt 1 ]; then
  echo "Usage: deploy/ec2/deploy-ec2.sh ubuntu@host [secrets/ordly.pem]" >&2
  exit 1
fi

TARGET="$1"
SSH_KEY="${2:-secrets/ordly.pem}"
JAR_PATH="$(find build/libs -maxdepth 1 -type f -name '*.jar' ! -name '*plain.jar' | head -n 1)"

if [ -z "${JAR_PATH}" ]; then
  echo "No runnable jar found in build/libs. Run ./gradlew clean bootJar first." >&2
  exit 1
fi

SSH_ARGS=()
if [ -n "${SSH_KEY}" ]; then
  SSH_ARGS=(-i "${SSH_KEY}")
fi

scp "${SSH_ARGS[@]}" "${JAR_PATH}" "${TARGET}:/tmp/ordlybot.jar"
ssh "${SSH_ARGS[@]}" "${TARGET}" "sudo install -m 0644 /tmp/ordlybot.jar /opt/ordlybot/ordlybot.jar && rm /tmp/ordlybot.jar && sudo systemctl restart ordlybot && sudo systemctl --no-pager --full status ordlybot"
