#!/bin/bash
# Sign the Kanz build with his own key.
#
# The keystore is never stored here. Set the environment first:
#
#   export KANZ_KS=/path/to/kanz.jks
#   export KANZ_KS_PASS='the store password'
#   export KANZ_KEY_ALIAS=k            # the alias used for 4.34
#   export KANZ_EXPECTED_SHA256='ab:cd:...'   # optional, from the installed app
#
# Then:  bash android/sign.sh
#
# The script refuses to produce a release APK when the certificate it just
# signed with does not match the fingerprint of the build already on his phone,
# because a mismatch means the phone will refuse the update.
set -e
cd "$(dirname "$0")"
: "${KANZ_KS:?set KANZ_KS to the keystore path}"
: "${KANZ_KS_PASS:?set KANZ_KS_PASS to the keystore password}"
: "${KANZ_KEY_ALIAS:?set KANZ_KEY_ALIAS to the key alias}"
BT=/home/sandbox/android/build-tools/34.0.0
AJ=/home/sandbox/android/platforms/android-33/android.jar
JDK=/home/sandbox/android/jdk-17.0.11+9

# 1. build the unsigned, aligned APK
bash build.sh --unsigned-only

# 2. sign it with his key
"$BT/apksigner" sign --ks "$KANZ_KS" --ks-key-alias "$KANZ_KEY_ALIAS" \
  --ks-pass "pass:$KANZ_KS_PASS" --key-pass "pass:$KANZ_KS_PASS" \
  --out out/kanz-4.35.apk out/aligned.apk

# 3. verify: what the phone will check
"$BT/apksigner" verify --print-certs out/kanz-4.35.apk | tee out/cert.txt
GOT=$(grep -m1 "SHA-256 digest" out/cert.txt | awk '{print $NF}')
echo "signed certificate SHA-256: $GOT"
if [ -n "$KANZ_EXPECTED_SHA256" ]; then
  if [ "$GOT" != "$KANZ_EXPECTED_SHA256" ]; then
    echo "STOP: this certificate is not the one the installed app is signed with."
    echo "The phone will refuse the update. Nothing was shipped."
    exit 2
  fi
  echo "certificate matches the installed app"
fi
ls -la out/kanz-4.35.apk
echo
echo "If he prefers to sign it himself:"
echo "  apksigner sign --ks <keystore> --ks-key-alias <alias> --out kanz-4.35.apk out/aligned.apk"
