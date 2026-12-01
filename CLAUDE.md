<!-- moonlight-android agent rules: shared modules + fork specifics -->
@~/dev/notes/agentic-os/claude/core/docs.md
@~/dev/notes/agentic-os/claude/core/methodology.md
@~/dev/notes/agentic-os/claude/core/git.md
@~/dev/notes/agentic-os/claude/core/tracking.md

# project

Fork of Moonlight for Android (game streaming client), used to stream a
Fedora/NVIDIA (GTX 960, X11) PC to a Samsung S24.

- Build, signing, CI, install and upstream merges: Docs/android.md
- Hotkey overlay (fork feature, layout JSON, code map): Docs/hotkeys.md
- In-app updates from GitHub releases (update.json, CI, testing): Docs/updates.md
- Pinch zoom / two-finger pan of the stream: Docs/zoom.md
- Stream link (moonlightfork://stream, the notes app's Stream PC): Docs/stream-link.md
- fork-only manifest entries go in app/src/fork/AndroidManifest.xml
- keep fork-only build settings in app/fork.gradle; keep upstream files'
  diffs small so `git merge upstream/master` stays easy
- tracking notes (todo, backlog, bug report, done): `~/dev/notes/agentic-os/projects/moonlight-android/`
