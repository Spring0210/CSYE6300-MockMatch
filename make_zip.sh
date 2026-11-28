#!/usr/bin/env bash
# Packages the Canvas submission:  ./make_zip.sh 4   ->  Group4_Milestone1.zip
set -euo pipefail
cd "$(dirname "$0")"
GROUP="${1:?usage: ./make_zip.sh <group-number>}"
NAME="Group${GROUP}_Milestone1"

python3 docs/build_doc.py            # regenerate diagrams + PDF from the latest team info
STAGE="$(mktemp -d)/$NAME"
mkdir -p "$STAGE"
cp -R src docs pom.xml run.sh README.md "$STAGE"/
cp docs/Milestone1_Document.pdf "$STAGE/${NAME}_Document.pdf"
find "$STAGE" \( -name '.DS_Store' -o -name '__pycache__' \) -prune -exec rm -rf {} +
rm -f "$NAME.zip"
(cd "$(dirname "$STAGE")" && zip -qr - "$NAME") > "$NAME.zip"
echo "Created $NAME.zip"
unzip -l "$NAME.zip" | tail -1
