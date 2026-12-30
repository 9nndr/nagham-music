# Nagham Music signing key (permanent)

Every Nagham Music build is signed with **one** key, so each new version installs straight over the
previous one on the phone. Never replace it: a different key makes Android refuse the update and
forces an uninstall, which loses downloads, playlists and settings.

| | |
| --- | --- |
| Key alias | `nagham` |
| Key | RSA 4096, SHA384withRSA |
| Valid until | 2054-05-17 |
| Certificate SHA-256 | `58:C6:F7:02:79:4F:B3:9F:23:C9:18:E4:2B:39:6B:0C:E1:AF:FB:FC:20:12:8C:D7:73:49:D3:ED:11:BB:45:4B` |
| Keystore password | in the owner's Instinct vault, entry **"Nagham Music signing keystore"** |

## Where the key lives

1. **GitHub Actions secrets** in this repo: `KEYSTORE_B64` (base64 of `nagham.keystore`),
   `STORE_PASSWORD`, `KEY_PASSWORD`, `KEY_ALIAS`. The workflow decodes them into `release.keystore`
   and `app/build.gradle.kts` signs the release APK with it.
2. **`signing/keystore.enc`** in this repo: the same keystore encrypted with AES-256-CBC (PBKDF2,
   200000 iterations) using that vault password. This is the backup if the secrets are ever lost.

## Restoring the keystore

```bash
openssl enc -d -aes-256-cbc -pbkdf2 -iter 200000 -in signing/keystore.enc -out nagham.keystore
base64 -w0 nagham.keystore | gh secret set KEYSTORE_B64 --repo 9nndr/nagham-music
```

## Checking a build

`scripts/verify-signing.sh <apk>` pins the certificate above and fails the build when a different key
signed the APK.
