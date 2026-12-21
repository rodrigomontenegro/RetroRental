# Android release signing

RetroRental debug builds are installable for testing, but public updates need one permanent signing identity. Android only accepts an update when it is signed with the same key as the installed release.

## Prepared pipeline

Pushing a tag such as `v0.2.0` runs `.github/workflows/release.yml`. The workflow restores the keystore only inside the temporary GitHub runner, builds the release APK, verifies its signature, uploads it as a workflow artifact, and publishes it in GitHub Releases.

The workflow does nothing on normal branches and pull requests. No keystore or password belongs in the repository.

## Required repository secrets

- `ANDROID_KEYSTORE_BASE64`: base64-encoded JKS or PKCS12 keystore.
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: permanent key alias.
- `ANDROID_KEY_PASSWORD`: key password.

Keep an offline backup of the original keystore and passwords. Losing the key means existing users cannot install future updates over the old app.

## Release identity

The current application ID is `com.rodrigomontenegro.retrorental`. It must be considered permanent before the first public signed release. The prepared initial public version is `0.2.0` with version code `2`.

## Confirmed release policy

- Keep the permanent application ID `com.rodrigomontenegro.retrorental`.
- Distribute the first public releases through GitHub Releases.
- Create one permanent release key, keep an encrypted offline backup, and store its passwords in a password manager.
- Do not create the first public tag until the four GitHub Actions secrets are configured and the backup has been tested.
