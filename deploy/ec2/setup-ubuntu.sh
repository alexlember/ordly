#!/usr/bin/env bash
set -euo pipefail

if [ "$#" -lt 1 ]; then
  echo "Usage: deploy/ec2/setup-ubuntu.sh ubuntu@host [secrets/ordly.pem]" >&2
  exit 1
fi

TARGET="$1"
SSH_KEY="${2:-secrets/ordly.pem}"

APP_USER=ordlybot
APP_GROUP=ordlybot
APP_HOME=/var/lib/ordlybot
APP_DIR=/opt/ordlybot
CONFIG_DIR=/etc/ordlybot

LOCAL_ENV=secrets/ordlybot.env
LOCAL_GOOGLE_CREDENTIALS=secrets/ordlybot-8aa20c51e359.json
REMOTE_GOOGLE_CREDENTIALS=google-account.json
SERVICE_FILE=deploy/ec2/ordlybot.service

for required_file in "${SSH_KEY}" "${LOCAL_ENV}" "${LOCAL_GOOGLE_CREDENTIALS}" "${SERVICE_FILE}"; do
  if [ ! -f "${required_file}" ]; then
    echo "Required file is missing: ${required_file}" >&2
    exit 1
  fi
done

SSH_ARGS=(-i "${SSH_KEY}")

scp "${SSH_ARGS[@]}" "${SERVICE_FILE}" "${TARGET}:/tmp/ordlybot.service"
scp "${SSH_ARGS[@]}" "${LOCAL_ENV}" "${TARGET}:/tmp/ordlybot.env"
scp "${SSH_ARGS[@]}" "${LOCAL_GOOGLE_CREDENTIALS}" "${TARGET}:/tmp/${REMOTE_GOOGLE_CREDENTIALS}"

ssh "${SSH_ARGS[@]}" "${TARGET}" \
  "APP_USER='${APP_USER}' APP_GROUP='${APP_GROUP}' APP_HOME='${APP_HOME}' APP_DIR='${APP_DIR}' CONFIG_DIR='${CONFIG_DIR}' REMOTE_GOOGLE_CREDENTIALS='${REMOTE_GOOGLE_CREDENTIALS}' bash -s" <<'REMOTE_SCRIPT'
set -euo pipefail

if ! command -v apt >/dev/null 2>&1; then
  echo "This setup script expects Ubuntu with apt." >&2
  exit 1
fi

sudo apt update
sudo apt install -y openjdk-21-jre-headless

if ! getent group "${APP_GROUP}" >/dev/null 2>&1; then
  sudo groupadd --system "${APP_GROUP}"
fi

if ! id "${APP_USER}" >/dev/null 2>&1; then
  sudo useradd --system --gid "${APP_GROUP}" --home-dir "${APP_HOME}" --shell /usr/sbin/nologin "${APP_USER}"
else
  sudo usermod --gid "${APP_GROUP}" "${APP_USER}"
fi

sudo mkdir -p "${APP_HOME}/data" "${APP_DIR}" "${CONFIG_DIR}"
sudo chown -R "${APP_USER}:${APP_GROUP}" "${APP_HOME}"
sudo chown root:root "${APP_DIR}"
sudo chown "root:${APP_GROUP}" "${CONFIG_DIR}"
sudo chmod 755 "${APP_DIR}"
sudo chmod 750 "${CONFIG_DIR}"

sudo install -m 0644 /tmp/ordlybot.service /etc/systemd/system/ordlybot.service
sudo install -m 0640 -o root -g "${APP_GROUP}" /tmp/ordlybot.env "${CONFIG_DIR}/ordlybot.env"
sudo install -m 0640 -o root -g "${APP_GROUP}" "/tmp/${REMOTE_GOOGLE_CREDENTIALS}" "${CONFIG_DIR}/${REMOTE_GOOGLE_CREDENTIALS}"
rm -f /tmp/ordlybot.service /tmp/ordlybot.env "/tmp/${REMOTE_GOOGLE_CREDENTIALS}"

sudo systemctl daemon-reload
sudo systemctl enable ordlybot

echo "Setup complete. Deploy the jar, then run:"
echo "  sudo systemctl restart ordlybot"
REMOTE_SCRIPT
