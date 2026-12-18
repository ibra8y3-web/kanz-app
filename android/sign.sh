#!/bin/bash
# Sign the Kanz build with his own key.
#
# The keystore is never stored here. Set the environment first:
#
#   export KANZ_KS=/path/to/kanz.jks
#   export KANZ_KS_PASS='the store password'
#   export KANZ_KEY_ALIAS=k            # the alias used for 4.34
#   export KANZ_EXPECTED_SHA256='...'  # optional; defaults to the 4.34 fingerprint below
#
# Then:  bash android/sign.sh
#
# The script refuses to produce a release APK when the certificate it just
# signed with does not match the fingerprint of the build already on his phone,
# because a mismatch means the phone will refuse the update.
set -e
cd "$(dirname "$0")"

# The certificate of the build already on his phone (Kanz 4.34, signed with the
# alias "k", DN "CN=Almasdar Store"). Reported from the reference APK; the check
# below re-verifies it against that APK whenever the file is available here.
KANZ_34_SHA256="5E:71:8A:14:13:5B:77:EF:05:6E:D6:D8:D4:08:88:87:CB:8F:E7:B7:07:7A:FF:99:DC:EC:40:A8:DA:05:DE:3E"
REF_APK=${KANZ_REF_APK:-/downloads/kanz-4.34-5b18d38e.apk}
: "${KANZ_EXPECTED_SHA256:=$KANZ_34_SHA256}"
: "${KANZ_KS:?set KANZ_KS to the keystore path}"
: "${KANZ_KS_PASS:?set KANZ_KS_PASS to the keystore password}"
: "${KANZ_KEY_ALIAS:?set KANZ_KEY_ALIAS to the key alias}"
BT=/home/sandbox/android/build-tools/34.0.0
AJ=/home/sandbox/android/platforms/android-33/android.jar
JDK=/home/sandbox/android/jdk-17.0.11+9

# 0. if the installed build is here, confirm the fingerprint we are aiming for
if [ -f "$REF_APK" ]; then
  REF=$("$BT/apksigner" verify --print-certs "$REF_APK" | grep -m1 "SHA-256 digest" | awk '{print $NF}')
  echo "reference APK certificate: $REF"
  # apksigner prints the digest without separators; accept either spelling.
  norm() { echo "$1" | tr -d ':' | tr 'A-F' 'a-f'; }
  if [ "$(norm "$REF")" != "$(norm "$KANZ_EXPECTED_SHA256")" ]; then
    echo "STOP: the expected fingerprint does not match the reference APK."
    exit 2
  fi
fi

# 1. build the unsigned, aligned APK
bash build.sh --unsigned-only

# 2. sign it with his key
"$BT/apksigner" sign --ks "$KANZ_KS" --ks-key-alias "$KANZ_KEY_ALIAS" \
  --ks-pass "pass:$KANZ_KS_PASS" --key-pass "pass:$KANZ_KS_PASS" \
  --out out/kanz-4.49.apk out/aligned.apk

# 3. verify: what the phone will check
"$BT/apksigner" verify --print-certs out/kanz-4.49.apk | tee out/cert.txt
GOT=$(grep -m1 "SHA-256 digest" out/cert.txt | awk '{print $NF}')
echo "signed certificate SHA-256: $GOT"
if [ -n "$KANZ_EXPECTED_SHA256" ]; then
  norm() { echo "$1" | tr -d ':' | tr 'A-F' 'a-f'; }
  if [ "$(norm "$GOT")" != "$(norm "$KANZ_EXPECTED_SHA256")" ]; then
    echo "STOP: this certificate is not the one the installed app is signed with."
    echo "The phone will refuse the update. Nothing was shipped."
    echo "If the backup uses another alias, list them and pick the one whose"
    echo "certificate matches:  keytool -list -v -keystore \"$KANZ_KS\""
    exit 2
  fi
  echo "certificate matches the installed app"
fi
ls -la out/kanz-4.49.apk
echo
echo "If he prefers to sign it himself:"
echo "  apksigner sign --ks <keystore> --ks-key-alias <alias> --out kanz-4.49.apk out/aligned.apk"
