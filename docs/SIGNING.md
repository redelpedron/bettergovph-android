# Release signing with GitHub secrets

The release APK is signed in GitHub Actions with a keystore that you create
once and store as repository secrets. The keystore never goes into git.

**Keep a backup of the keystore and both passwords somewhere safe (a password
manager).** If you lose them you can't ship an update that installs over the
existing app; users would have to uninstall first.

## 1. Create the keystore

You need `keytool`, which comes with any JDK (Android Studio bundles one under
`jbr/bin`). Run this outside the repository folder:

```sh
keytool -genkeypair -v \
  -keystore govinfo-release.jks \
  -storetype PKCS12 \
  -alias govinfo \
  -keyalg RSA -keysize 4096 \
  -validity 10000
```

It asks for:

1. **A keystore password.** Use a long random one.
2. **Your name, organization, city, province and country code (PH).** These
   go into the certificate; anything sensible works.
3. **A key password.** With PKCS12, keytool uses the keystore password for the
   key as well. Use the same value for both secrets below.

`-validity 10000` is about 27 years, which Google Play requires to extend past
2033.

Check it:

```sh
keytool -list -v -keystore govinfo-release.jks -alias govinfo
```

## 2. Base64-encode it

GitHub secrets hold text, so the binary keystore is stored as base64 on a
single line.

macOS:

```sh
base64 -i govinfo-release.jks | tr -d '\n' > govinfo-release.jks.base64
```

Linux:

```sh
base64 -w 0 govinfo-release.jks > govinfo-release.jks.base64
```

Windows (PowerShell):

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("govinfo-release.jks")) | Set-Content -NoNewline govinfo-release.jks.base64
```

## 3. Add the four repository secrets

In the repository on GitHub: **Settings → Secrets and variables → Actions →
New repository secret**. Add:

| Name | Value |
| --- | --- |
| `SIGNING_KEYSTORE_BASE64` | the whole contents of `govinfo-release.jks.base64` |
| `SIGNING_STORE_PASSWORD` | the keystore password |
| `SIGNING_KEY_ALIAS` | `govinfo` (the `-alias` you used) |
| `SIGNING_KEY_PASSWORD` | the key password (same as the keystore password for PKCS12) |

Or with the GitHub CLI, from the folder that holds the files:

```sh
gh secret set SIGNING_KEYSTORE_BASE64 < govinfo-release.jks.base64
gh secret set SIGNING_STORE_PASSWORD
gh secret set SIGNING_KEY_ALIAS --body govinfo
gh secret set SIGNING_KEY_PASSWORD
```

(`gh secret set` without `--body` prompts for the value, so passwords stay out
of your shell history.)

Then delete `govinfo-release.jks.base64`. Keep `govinfo-release.jks` only in
your backup.

## 4. Build

Run the **Android** workflow from the Actions tab (**Run workflow**), or push
a `v*` tag; plain pushes only run the tests. The run decodes the keystore into the runner's temp folder,
signs the APK, prints the certificate with `apksigner verify`, deletes the
keystore and uploads `BetterGovPH-lite-<version>.apk` as an artifact.

To publish a release:

```sh
git tag v0.1.0
git push origin v0.1.0
```

If `SIGNING_KEYSTORE_BASE64` is missing, the run warns and uploads a debug APK instead of a signed release.

## Rotating or replacing the key

Android only installs an update signed with the same key. Changing the key
means users must uninstall first, unless you use APK Signature Scheme v3 key
rotation (`apksigner rotate`), which is beyond this guide.
