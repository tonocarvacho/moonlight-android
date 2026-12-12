@~/dev/notes/agentic-os/claude/core.md

# moonlight-android
Fork of Moonlight for Android (game streaming client), streams my Fedora PC to
a Samsung S24.
- core code rules apply to fork-only files; upstream files keep upstream style
  and minimal diffs so `git merge upstream/master` stays easy
- fork-only manifest entries: app/src/fork/AndroidManifest.xml; fork-only build
  settings: app/fork.gradle
- remotes: `upstream` = moonlight-stream/moonlight-android, `origin` = ours; update with
  `git fetch upstream && git merge upstream/master && git submodule update --init --recursive`, then keep the
  workflow's `NDK` equal to `ndkVersion` in app/build.gradle
- app ids: release `com.tonycgames.moonlight.unofficial`, debug `com.tonycgames.moonlight.debug` (both install
  beside the official app); versionCode = upstream x 1000 + CI run number
- CI (push to master): `assembleNonRootRelease`, signed, release `v<version>` with `moonlight.apk` + `update.json`
  (in-app updater); secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, variable `ANDROID_KEY_ALIAS`
- signing key in `~/.android-keys/moonlight/`, never in the repo; losing it = users must uninstall and re-pair
- local build: `JAVA_HOME=~/.jdks/jdk-21.0.13.1+2 ANDROID_HOME=~/Android/Sdk ./gradlew assembleNonRootDebug`,
  `adb install -r app/build/outputs/apk/nonRoot/debug/app-nonRoot-debug.apk`; ignore the `root` flavor
- "App not installed" on update = other signing key or lower versionCode; PC offline on mobile data = add the PC by
  its Tailscale IP (the fork has its own PC list)
