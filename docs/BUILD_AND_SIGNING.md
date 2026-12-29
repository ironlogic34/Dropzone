# Android APK build and update signing

Dropzone is an Android APK project. GitHub Actions performs the build and publishes the APK as a workflow artifact.

## Why signing must be set up before the first installation

Android installs an APK update only when all three conditions are met:

1. The package/application ID is unchanged.
2. The APK is signed with the same signing certificate as the installed version.
3. The new APK has a higher version code.

Dropzone's application ID is fixed as `com.ironlogic.dropzone`. GitHub Actions uses its run number as the version code, so each new workflow run gets a higher version code. Do not install a debug-preview APK as the main app; its package ID also has a `.debug` suffix and it is not the release build.

## Create a permanent signing key

Create the key once on a trusted device with Java's `keytool` available. Keep the resulting keystore file and its passwords private and backed up. Losing the keystore means future APKs cannot update the app already installed with that key.

Run:

```sh
keytool -genkeypair -v \
  -keystore dropzone-release.jks \
  -alias dropzone \
  -keyalg RSA -keysize 3072 \
  -validity 10000
```

Use a strong keystore password and remember the key password. The alias in this command is `dropzone`.

Encode the keystore for GitHub Actions:

```sh
base64 dropzone-release.jks | tr -d '\n' > dropzone-release-base64.txt
```

Copy the contents of that text file into the first repository Actions secret below. Do not commit either file to Git.

## Add these repository Actions secrets

Open the repository's Settings, then Secrets and variables, then Actions, and add:

| Secret name | Secret value |
|---|---|
| `DROPZONE_KEYSTORE_BASE64` | Entire base64 text from `dropzone-release-base64.txt` |
| `DROPZONE_KEYSTORE_PASSWORD` | Keystore password |
| `DROPZONE_KEY_ALIAS` | `dropzone` |
| `DROPZONE_KEY_PASSWORD` | Key password |

The workflow decodes the keystore on the runner, signs the release APK, and removes the temporary key when the runner is discarded. No signing key is stored in the repository.

## Build and install

After all four secrets are configured, open the Actions tab and run **Android APK** using **Run workflow**, or push a commit to this development branch. Download the artifact named `dropzone-v0.1.0-release` and install its APK.

For later updates, download the release artifact from a newer workflow run and install it over the existing Dropzone app. Do not uninstall the existing app and do not replace the original keystore.

## Debug artifact

The workflow also produces `dropzone-debug-preview` to check that the project compiles. It is a development-only build and is not the APK to keep installed for normal use.
