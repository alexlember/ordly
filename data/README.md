# OrdlyBot SQLite Notes

Production database path on the server:

```text
/var/lib/ordlybot/data/bot.db
```

Local default database path:

```text
data/bot.db
```

## Open The Database

On the EC2 server:

```bash
sudo sqlite3 /var/lib/ordlybot/data/bot.db
```

Locally:

```bash
sqlite3 data/bot.db
```

Useful SQLite shell commands:

```sql
.tables
.schema
.schema words
.headers on
.mode column
.quit
```

## Quick Health Checks

Count rows in the main tables:

```sql
SELECT 'words' AS table_name, COUNT(*) AS rows FROM words
UNION ALL
SELECT 'users', COUNT(*) FROM users
UNION ALL
SELECT 'user_word_stats', COUNT(*) FROM user_word_stats;
```

Count words by category:

```sql
SELECT type, COUNT(*) AS words
FROM words
GROUP BY type
ORDER BY words DESC;
```

Newest imported words:

```sql
SELECT id, type, canonical_form, created_at, imported_at
FROM words
ORDER BY created_at DESC
LIMIT 20;
```

Duplicate check by canonical key:

```sql
SELECT type, canonical_form, COUNT(*) AS duplicates
FROM words
GROUP BY type, canonical_form
HAVING COUNT(*) > 1;
```

## Users And Practice

Known users:

```sql
SELECT telegram_id, username, first_name, total_words_viewed, last_seen_at
FROM users
ORDER BY last_seen_at DESC;
```

Most viewed words:

```sql
SELECT w.id, w.type, w.canonical_form, SUM(s.view_count) AS views
FROM user_word_stats s
JOIN words w ON w.id = s.word_id
GROUP BY w.id, w.type, w.canonical_form
ORDER BY views DESC
LIMIT 20;
```

Recent practice events:

```sql
SELECT s.telegram_id, u.username, w.type, w.canonical_form, s.view_count, s.last_viewed_at
FROM user_word_stats s
JOIN words w ON w.id = s.word_id
LEFT JOIN users u ON u.telegram_id = s.telegram_id
ORDER BY s.last_viewed_at DESC
LIMIT 30;
```

Views by user and category:

```sql
SELECT u.username, w.type, SUM(s.view_count) AS views
FROM user_word_stats s
JOIN words w ON w.id = s.word_id
LEFT JOIN users u ON u.telegram_id = s.telegram_id
GROUP BY u.username, w.type
ORDER BY u.username, views DESC;
```

## Backups

Create a safe SQLite backup on the server:

```bash
sudo sqlite3 /var/lib/ordlybot/data/bot.db ".backup '/tmp/bot.db.backup'"
sudo chown ubuntu:ubuntu /tmp/bot.db.backup
```

Download it locally:

```bash
scp -i secrets/ordly.pem ubuntu@ec2-54-159-214-86.compute-1.amazonaws.com:/tmp/bot.db.backup ./bot.db.backup
```

For manual writes or restores, stop the service first:

```bash
sudo systemctl stop ordlybot
sudo systemctl start ordlybot
```
