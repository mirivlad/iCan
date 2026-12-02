#!/usr/bin/env bash
# The private key and password remain on the authorized signing machine.
set -euo pipefail
if [ "$#" -ne 2 ]; then echo "Usage: $0 unsigned.apk signed.apk" >&2; exit 2; fi
key_dir="${ICAN_SIGNING_DIR:-$HOME/.local/share/ican-signing}"
if command -v apksigner >/dev/null; then
    signer=(apksigner)
else
    signer=(java -cp "${ICAN_APKSIGNER_CLASSPATH:-$HOME/.local/share/ican-build-tools/extracted/usr/share/java/*}" com.android.apksigner.ApkSignerTool)
fi
"${signer[@]}" sign --ks "$key_dir/ican.p12" --ks-type PKCS12 --ks-key-alias ican --ks-pass "file:$key_dir/password" --key-pass "file:$key_dir/password" --out "$2" "$1"
"${signer[@]}" verify --verbose --print-certs "$2"
sha256sum "$2"
