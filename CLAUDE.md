@~/dev/notes/agentic-os/claude/core.md
@~/dev/notes/agentic-os/claude/tracking.md

# moonlight-android
Fork of Moonlight for Android (game streaming client), streams my Fedora PC to
a Samsung S24.
- core code rules apply to fork-only files; upstream files keep upstream style
  and minimal diffs so `git merge upstream/master` stays easy
- fork-only manifest entries: app/src/fork/AndroidManifest.xml; fork-only build
  settings: app/fork.gradle
- docs: Docs/android.md (build, signing, CI, install, upstream merges),
  hotkeys.md (hotkey overlay), updates.md (in-app updates), zoom.md (pinch
  zoom/pan), stream-link.md (moonlightfork://stream)
- tracking: `~/dev/notes/agentic-os/projects/moonlight-android/`
