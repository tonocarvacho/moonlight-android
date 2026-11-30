# Stream link (moonlightfork://stream)

A link that starts the stream with no taps in Moonlight: the notes app's
☰ → **Stream PC** opens it (notes-app `Docs/stream.md`). It turns Tailscale
on when needed, and leaving Moonlight ends everything: the app on the PC,
Tailscale (if the link turned it on) and Moonlight itself.

```
moonlightfork://stream                 the only paired PC, app "Desktop"
moonlightfork://stream?pc=NAME         that PC (its name in the PC list)
moonlightfork://stream?app=NAME        that app (any case, e.g. Steam)
```

From a web page (Chrome / a TWA) it is an intent link naming the package and
an APK to download when the fork isn't installed:
`intent://stream#Intent;scheme=moonlightfork;package=com.tonycgames.moonlight.unofficial;S.browser_fallback_url=<url-encoded APK url>;end`.
Debug builds answer the same link (package `com.tonycgames.moonlight.debug`).

## Flow

1. **PC** (`Pcs`): `pc=` by name, else the only paired PC (saved server
   certificate); none or several: the PC list opens instead.
2. **App** (`CachedApps`): `app=`, default `Desktop`, found in the app list
   Moonlight cached for the PC; not cached yet: the PC's app list opens.
3. **Tailscale** (`Tailscale`, `VpnWait`): no VPN up → asks the Tailscale app
   to connect: its no-UI `AutomationActivity` (`com.tailscale.ipn.CONNECT_VPN`,
   newer versions), else a broadcast to its `IPNReceiver` (1.9x releases). A
   see-through screen shows "Connecting Tailscale" until a VPN network is up
   (10 s at most), then `PcProbe` waits for the PC to answer a TCP connect on
   its saved addresses (8 s at most): that sets up the tunnel, so Moonlight's
   first poll doesn't call the PC offline. Not installed: straight on.
4. **Hand over**: `ShortcutTrampoline` (upstream) in a fresh task
   (`NEW_TASK | CLEAR_TASK`) wakes / polls the PC and starts the stream.
5. **End** (`StreamSession`): watches Moonlight's screens (activity
   lifecycle callbacks; upstream's `Game` is untouched). When none is on
   screen any more (swipe back to the notes app, home, lock, another app):
   - quits the app on the PC (`PcQuit`, like "Quit session"), over Tailscale
     while it's still up,
   - turns Tailscale off (`DISCONNECT_VPN` broadcast) only if the link turned
     it on; one you had on stays on,
   - closes Moonlight: every task finished and removed from recents.

Cancelling the spinner, or leaving while it waits, turns Tailscale back off.
Android doesn't let one app close another, so Tailscale's process may stay
cached, but with its VPN off it does nothing (no key icon).

## Files

`app/src/fork/AndroidManifest.xml` declares `StreamLink` (exported,
BROWSABLE, own task affinity, see-through `StreamLinkTheme`) and the
`<queries>` entry for `com.tailscale.ipn`; `app/fork.gradle` merges it into
every build (`sources.manifests.addStaticManifestFile`), so upstream's
manifest stays untouched. Code: `app/src/main/java/com/limelight/streamlink/`.

## Why Tailscale and not our own tunnel

The notes app's WebRTC connection could carry the stream without Tailscale,
but a data channel runs on SCTP, whose congestion control slows down and
queues on packet loss; Moonlight's UDP video expects packets as-is (FEC
repairs losses). Tailscale (WireGuard, plain UDP, direct) adds no buffering.
Building Tailscale into the fork (`tsnet`) was also dropped: a relay for every
Moonlight port, a slower first connection, +20–30 MB.

## Testing

```sh
adb shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE \
  -d 'moonlightfork://stream' com.tonycgames.moonlight.debug
adb shell dumpsys activity broadcasts history | grep -A2 VPN   # CONNECT / DISCONNECT sent
adb shell dumpsys activity recents | grep moonlight            # gone after leaving
```

Without a real PC: put a fake paired PC (any X.509 certificate in
`ServerCert`) into `databases/computers4.db` of the debug build with
`run-as`: the link then goes straight to "Establishing connection".
