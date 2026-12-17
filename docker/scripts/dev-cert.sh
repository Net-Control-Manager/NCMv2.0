#!/bin/sh
# Creates a self-signed certificate for local HTTPS in docker/certs (git-ignored).
# Development only. Usage, from the repository root: ./docker/scripts/dev-cert.sh [domain]
set -eu

domain="${1:-localhost}"
mkdir -p docker/certs
cd docker/certs

# Stops Git Bash on Windows from rewriting "/CN=..." as a file path.
export MSYS_NO_PATHCONV=1

openssl req -x509 -newkey rsa:2048 -nodes -days 365 \
  -keyout privkey.pem -out fullchain.pem \
  -subj "/CN=$domain" -addext "subjectAltName=DNS:$domain"

# nginx runs as a different user than you and must be able to read the key.
chmod 644 privkey.pem

echo "Created docker/certs/fullchain.pem and privkey.pem for $domain."
