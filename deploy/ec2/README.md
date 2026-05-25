# Deploy OrdlyBot to EC2 t4g.micro

OrdlyBot is a Spring Boot Kotlin application. The runnable jar is CPU-architecture independent, so it can be built locally and run on an ARM64 EC2 instance as long as the server has Java 21.

Recommended EC2 setup:

- Ubuntu Server 24.04 LTS, or Ubuntu Server 22.04 LTS
- `t4g.micro` ARM64
- security group with SSH open only to your IP
- no inbound HTTP/HTTPS ports required when Telegram long polling is used

Telegram Bot API and Google Sheets API are reached through outbound HTTPS. Keep outbound traffic enabled in the security group.

## 1. First-Time Server Preparation

Use this section when the EC2 instance is new.

### Install Java and create app directories

SSH into the instance:

```bash
ssh -i secrets/ordly.pem ubuntu@ec2-54-159-214-86.compute-1.amazonaws.com
```

Install Java 21:

```bash
sudo apt update
sudo apt install -y openjdk-21-jre-headless
java -version
```

Create the application user and directories:

```bash
sudo useradd --system --home-dir /var/lib/ordlybot --shell /usr/sbin/nologin ordlybot
sudo mkdir -p /opt/ordlybot /etc/ordlybot /var/lib/ordlybot/data
sudo chown -R ordlybot:ordlybot /var/lib/ordlybot
sudo chown root:root /opt/ordlybot
sudo chown root:ordlybot /etc/ordlybot
sudo chmod 755 /opt/ordlybot
sudo chmod 750 /etc/ordlybot
```

### Prepare local secrets

The safe template lives in Git:

```text
deploy/ec2/ordlybot.env.example
```

Copy it locally into `secrets/`, then fill real values there:

```bash
cp deploy/ec2/ordlybot.env.example secrets/ordlybot.env
nano secrets/ordlybot.env
```

The local `secrets/` directory should contain:

```text
secrets/ordly.pem
secrets/ordlybot.env
secrets/ordlybot-8aa20c51e359.json
```

Required env values:

```env
TELEGRAM_BOT_TOKEN=
TELEGRAM_BOT_USERNAME=OrdlyBot

WORDS_SOURCE=google

GOOGLE_SHEETS_SPREADSHEET_ID=
GOOGLE_SHEETS_CREDENTIALS_PATH=/etc/ordlybot/google-account.json
GOOGLE_SHEETS_RANGE=A:Z
GOOGLE_SHEETS_SYNC_FROM=

SPREADSHEET_SYNC_ENABLED=true
SPREADSHEET_SYNC_CRON=0 0 21 * * TUE,THU

JAVA_OPTS=-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Dfile.encoding=UTF-8
```

`secrets/` is ignored by Git. Do not commit the real env file, SSH key, or Google credentials.

The EC2 service sets `TZ=Europe/Stockholm`, so the cron above runs at 21:00 Stockholm time on Tuesday and Thursday.

### Add Google Sheets credentials

In Google Cloud:

- enable Google Sheets API
- create a service account
- download the service account JSON
- share the spreadsheet with the service account email

Save the downloaded JSON locally as:

```text
secrets/ordlybot-8aa20c51e359.json
```

The setup script copies it to the server as:

```text
/etc/ordlybot/google-account.json
```

### Run server setup

From your local machine:

```bash
deploy/ec2/setup-ubuntu.sh ubuntu@ec2-54-159-214-86.compute-1.amazonaws.com secrets/ordly.pem
```

The setup script:

1. Installs Java 21.
2. Creates the `ordlybot` system user and directories.
3. Installs `ordlybot.service`.
4. Uploads `secrets/ordlybot.env` to `/etc/ordlybot/ordlybot.env`.
5. Uploads `secrets/ordlybot-8aa20c51e359.json` to `/etc/ordlybot/google-account.json`.

### Upload and start the first build

From your local machine:

```bash
./gradlew clean test bootJar
deploy/ec2/deploy-ec2.sh ubuntu@ec2-54-159-214-86.compute-1.amazonaws.com secrets/ordly.pem
```

Check logs:

```bash
sudo journalctl -u ordlybot -f
```

## 2. Deploying Code Changes

Use this section for normal releases when only the code changes and env variables stay the same.

Build locally:

```bash
./gradlew clean test bootJar
```

Upload the new jar and restart the service:

```bash
deploy/ec2/deploy-ec2.sh ubuntu@ec2-54-159-214-86.compute-1.amazonaws.com secrets/ordly.pem
```

The deploy script replaces only:

```text
/opt/ordlybot/ordlybot.jar
```

It does not touch:

```text
/etc/ordlybot/ordlybot.env
/etc/ordlybot/google-account.json
/var/lib/ordlybot/data/bot.db
```

Useful service commands:

```bash
sudo systemctl status ordlybot
sudo journalctl -u ordlybot -f
sudo systemctl restart ordlybot
sudo systemctl stop ordlybot
```

## Database

The SQLite database is stored on the server under:

```text
/var/lib/ordlybot/data/bot.db
```

Do not keep the production database in Git. Do not overwrite it during normal code deploys.

Before risky changes, back it up:

```bash
sudo systemctl stop ordlybot
sudo cp /var/lib/ordlybot/data/bot.db /var/lib/ordlybot/data/bot.db.backup-$(date +%Y%m%d-%H%M%S)
sudo systemctl start ordlybot
```

To download a backup to your local machine:

```bash
scp -i secrets/ordly.pem ubuntu@ec2-54-159-214-86.compute-1.amazonaws.com:/var/lib/ordlybot/data/bot.db ./bot.db.backup
```

If permission is denied, first copy it to `/tmp` on the server:

```bash
sudo cp /var/lib/ordlybot/data/bot.db /tmp/bot.db
sudo chown ubuntu:ubuntu /tmp/bot.db
```

Then download:

```bash
scp -i secrets/ordly.pem ubuntu@ec2-54-159-214-86.compute-1.amazonaws.com:/tmp/bot.db ./bot.db.backup
```

To restore a backup, stop the bot first:

```bash
sudo systemctl stop ordlybot
sudo install -m 0640 -o ordlybot -g ordlybot bot.db.backup /var/lib/ordlybot/data/bot.db
sudo systemctl start ordlybot
```

Because the project uses SQLite, keep only one running bot instance pointed at this database.
