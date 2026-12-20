# Building Oboro

Oboro keeps the existing standard flavor, Kotlin namespaces and Android engines.
Stable install identity: `app.oboro.reader`; minimum SDK: 26 (including Android 10+).
No Firebase configuration, upstream release repository, mirror token or PAT is required.

## Local validation

Use JDK 21 and Android SDK platform 36/build-tools 35.0.0. From the repository root:

```sh
./gradlew :app:assembleStandardRelease :app:testStandardReleaseUnitTest \
  :domain:testReleaseUnitTest :app:lintStandardRelease
bash .github/runner-files/test-apk-delivery.sh
```

The app tests cover the application; domain's Android multiplatform release unit-test
variant runs `domain/src/commonTest/.../ChapterRecognitionTest.kt`. Other library
modules currently have no test sources. CI uploads test XML/HTML, lint results and
`app/build/outputs/mapping/standardRelease`. Existing lint configuration does not
fail on every lint issue; inspect its report. No emulator/device test is implied.

## GitHub Actions artifacts

- PRs targeting `master` or `feat/oboro-redesign` run unsigned validation, including
  fork PRs. They never receive signing secrets. Their APK artifact is explicitly
  `unsigned-validation-only`, not an installable delivery.
- Pushes to those branches and manual **Oboro installable build** runs build the
  same multilingual `standardRelease`, test, then zipalign/sign/verify both
  `arm64-v8a` and `universal` APKs. Only final verified signed files are uploaded
  as `signed-installable`; missing/invalid signing credentials fail the job.
- APK badging must match `app.oboro.reader`, the expected versionCode and minSdk
  26. ABI coverage, `apksigner verify` and post-signing zip alignment are checked.
  Artifacts include certificate details, badging and SHA-256 checksums.
- Actions are pinned to verified official repository tag SHAs. The local reusable
  workflow avoids two independently maintained build/sign pipelines.
- Nothing creates a release, pushes to a repository, or mirrors externally.
  The old mirror workflow is a manual, credential-free no-op.

## One-time signing setup (repository owner only)

Create and securely back up a **dedicated persistent Oboro keystore**, separate
from upstream and debug keys, using your normal Android signing process. Do not
commit keys or passwords. This change does not create keys or configure secrets.
In the fork's Settings → Secrets and variables → Actions, add repository secrets:

| Secret | Value |
| --- | --- |
| `SIGNING_KEY` | Base64 encoding of the keystore file, without wrapping |
| `ALIAS` | Alias of its signing key |
| `KEY_STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password |

Base64 is an encoding, not encryption: keep its output private. Keep offline
backups of the keystore, alias, passwords and certificate fingerprint. Never
rotate this key casually: updates require the same certificate. Restrict write
access and review workflow changes before merging: trusted push/manual builds
can access these repository secrets. PRs use `pull_request`, not
`pull_request_target`. No secrets are inherited wholesale by the reusable job.

## Clone integration limits

The install package, app-private data and default `Oboro` storage folder are separate
from Yōkai. Import a backup to migrate a library; do not copy private app databases.
Choosing the same external download folder manually can still share files.

Tracker OAuth callbacks currently retain `yokai://` because their existing client
registrations belong to the upstream integration. With both apps installed, Android
may offer a callback chooser or route to an existing default. Fully independent
tracker login requires clone-owned provider registrations and matching redirects;
changing only the manifest scheme would break authentication. Upstream app updates
and Firebase reporting are disabled; local crash-log export remains available.

This first implementation pass supplies clone/build foundations and shared visual
styling, navigation and reader chrome. It is not yet a completed per-screen redesign
or a visually verified iOS replica. Device screenshots, accessibility checks and
release-build performance measurements remain required.

## Update-compatible version codes

`app/build.gradle.kts` accepts `-PoboroVersionCode=<positive integer>`.
Installable CI uses `1000000000 + github.run_number` from **build_push.yml**, one
counter shared across branches and manual runs. Re-runs retain their versionCode
(use a new run for a newer update); artifact names include run attempt. APKs from
PRs/local builds are not the installable version sequence. Installable runs are
serialized, though GitHub may replace pending concurrency jobs. Do not rename or
recreate the delivery workflow/counter, move repositories, or introduce another
signed delivery workflow without advancing the base above every delivered code.
Android's maximum accepted code is 2100000000; the delivery script enforces it.
For a local update over CI, explicitly choose a higher code, then coordinate the
CI base before distributing it. Codes must never decrease for the same identity.

Before distributing, actually test a clean install beside Yōkai and an update
over a previous Oboro build with the same key and a lower code. Confirm library,
backup, reading progress and Android 10/11 behavior on devices/emulators. CI APK
metadata/signature checks are not proof of installation, UI or runtime behavior.
