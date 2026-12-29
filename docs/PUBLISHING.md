# Publishing Sadhna Tracker

F-Droid (`fdroiddata` MR `!64496`) requires apps to be publicly maintained for **at least 6 months** (earliest eligible date: **June 27, 2027**). Until then, you can publish immediately via **GitHub Releases**, **Obtainium**, and **IzzyOnDroid**.

## 1. Back Up Your Release Signing Key (Important)

A local release keystore (`sadhna-release.keystore`) and `keystore.properties` (both gitignored) have been created.

- **Back up `sadhna-release.keystore` and `keystore.properties` somewhere safe outside this repo.** All future updates must be signed with the same key (`SHA-256: bbbaf9284623189a713eaa537a14b63d84c645bb36d5777fa90207eb5e4168bc`).
- Never commit `sadhna-release.keystore` or `keystore.properties` to git.

## 2. Publish `v1.1.0` on GitHub Releases (Enables Direct Download & Obtainium)

A signed APK for tag `v1.1.0` has already been built and verified:
- `SadhnaTracker-v1.1.0.apk`
- `SadhnaTracker-v1.1.0.apk.sha256`

1. Push the updated `main` branch (`git push origin main`) so `.github/workflows/release.yml` and the signing config are on GitHub.
2. Open `https://github.com/strangeinfinity/SadhnaTracker/releases/new`:
   - Choose tag **`v1.1.0`**
   - Title: **`Sadhna Tracker v1.1.0`**
   - Attach **`SadhnaTracker-v1.1.0.apk`** and **`SadhnaTracker-v1.1.0.apk.sha256`**
   - Publish release.

Users can now install and auto-update via **Obtainium** using `https://github.com/strangeinfinity/SadhnaTracker`.

### Automate Future Releases (`v1.1.1+`)

Add these 4 repository secrets in GitHub (**Settings → Secrets and variables → Actions**):
- `KEYSTORE_BASE64`: output of `base64 -w 0 sadhna-release.keystore`
- `KEYSTORE_PASSWORD`: `storePassword` from `keystore.properties`
- `KEY_ALIAS`: `keyAlias` from `keystore.properties` (`sadhna-release`)
- `KEY_PASSWORD`: `keyPassword` from `keystore.properties`

Then pushing any `v*` tag (`git tag v1.1.1 && git push origin v1.1.1`) will automatically test, build, sign, checksum, and publish a GitHub Release via `.github/workflows/release.yml`.

## 3. Submit to IzzyOnDroid (After `v1.1.0` GitHub Release Is Live)

Open a **New App Inclusion Request** issue at `https://codeberg.org/IzzyOnDroid/repo/issues` with the details below:

- **App Name:** Sadhna Tracker
- **Package Name:** `com.sadhna.tracker`
- **Source Repo:** `https://github.com/strangeinfinity/SadhnaTracker`
- **License:** `GPL-3.0-or-later`
- **Fastlane Metadata:** Present at `fastlane/metadata/android/en-US/` (includes `title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/2.txt`, `images/icon.png`, and `images/phoneScreenshots/1.png`–`5.png`)
- **Release APK:** Attached to GitHub Release `v1.1.0` (`SadhnaTracker-v1.1.0.apk`, ~1.7 MB, built from tag `v1.1.0` / commit `5719543208314a9be4df2b658ff58455511ecd77`)
- **Privacy / Permissions:** Zero permissions (no `INTERNET`), no ads, no analytics, no proprietary SDKs (`dependenciesInfo` disabled)
- **Notes:** Submitted to `fdroiddata` (`!64496`), closed due to F-Droid's 6-month minimum age policy; actively maintained on GitHub in the meantime.

## 4. Resubmit to F-Droid (After June 27, 2027)

Keep maintaining the repo with genuine commits/releases, update `docs/com.sadhna.tracker.yml` to the latest version/tag, and open a new `fdroiddata` merge request after **June 27, 2027** referencing `!64496`.
