# Stream link (moonlightfork://stream)

A link that starts the stream with no taps in Moonlight: the notes app's
☰ → **Stream PC** opens it (notes-app `Docs/stream.md`). Leaving the stream
goes back to the app that opened the link.

```
moonlightfork://stream                 the only paired PC, app "Desktop"
moonlightfork://stream?pc=NAME         that PC (its name in the PC list)
moonlightfork://stream?app=NAME        that app (any case, e.g. Steam)
```

From a web page (Chrome / a TWA) it is an intent link, which also names the
package and an APK to download when the fork isn't installed:

```
intent://stream#Intent;scheme=moonlightfork;package=com.tonycgames.moonlight.unofficial;
  S.browser_fallback_url=<url-encoded APK url>;end
```

Debug builds answer the same link (package `com.tonycgames.moonlight.debug`).

## Code

| File | Does |
| --- | --- |
| `app/src/fork/AndroidManifest.xml` | Declares `StreamLink` (exported, BROWSABLE, no UI, own task affinity) |
| `app/fork.gradle` | Merges that manifest into every build (`sources.manifests.addStaticManifestFile`), upstream's manifest untouched |
| `streamlink/StreamLink.java` | Picks the PC and app, starts `ShortcutTrampoline` in a fresh task (`NEW_TASK \| CLEAR_TASK`) and finishes |
| `streamlink/CachedApps.java` | Finds the app by name in the app list Moonlight cached for the PC |

## Choices

- **PC**: `pc=` by name; else the only PC with a saved server certificate
  (paired). None or several: the PC list opens instead.
- **App**: `app=`, default `Desktop` (Sunshine's built-in app). Found in the
  cached app list (written whenever the PC's app list is shown); not cached
  yet: the PC's app list opens (and a running game is resumed), as a PC
  shortcut does.
- `ShortcutTrampoline` (upstream) does the rest: wakes the PC (Wake-on-LAN),
  polls it, then starts the stream, or asks before quitting another running
  app, or shows "PC offline" / "not paired".
- **Fresh task**: the trampoline's task is cleared, so a PC list left open in
  the background doesn't sit under the stream: Back / ending the stream
  returns to the notes app. A stream still open in picture-in-picture is
  restarted (reconnects).
- Any app or web page can open the link. The worst it can do is start a
  stream of your own paired PC on your own phone (or open an app from its
  list); nothing leaves the phone.

## Network

The link changes nothing about how the PC is reached: Tailscale, with the PC
added by its Tailscale IP ([android.md](android.md) → Troubleshooting).
Tunnelling the stream through the notes app's WebRTC connection was dropped:
SCTP congestion control on lossy links adds stutter that WireGuard (plain
UDP) doesn't.

## Testing

```sh
adb shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE \
  -d 'moonlightfork://stream' com.tonycgames.moonlight.debug
```

Without a real PC: put a fake paired PC (any X.509 certificate in
`ServerCert`) into `databases/computers4.db` of the debug build with
`run-as`: the link then goes straight to "Establishing connection".
