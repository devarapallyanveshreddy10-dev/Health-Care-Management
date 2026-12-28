#!/bin/sh
set -eu
cd "$(dirname "$0")"
if [ -f caredesk.jar ]; then
    jar=caredesk.jar
else
    sh mvnw -B -ntp clean package
    jar=target/caredesk.jar
fi
echo "Open http://127.0.0.1:${PORT:-8080}/ when the server is ready."
exec java -jar "$jar"
