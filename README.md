# Capacitor Video Player Plugin: Native Fullscreen Video for iOS and Android

<a id="capgocapacitor-video-player"></a>

Play videos in a native fullscreen player in your Capacitor app, with subtitles, picture in picture and Chromecast support.

`@capgo/capacitor-video-player` is a Capacitor plugin for iOS, Android and Web, usable in Ionic and plain Capacitor apps. It plays videos in a native fullscreen player on iOS and Android and in an embedded player on the web, with subtitles, picture in picture, DRM playback (FairPlay on iOS, Widevine on Android) and Chromecast.

<a href="https://capgo.app/?ref=plugin_video_player"><img src="https://capgo.app/readme-banner.svg?repo=Cap-go/capacitor-video-player" alt="Capgo - Build Capacitor apps with AI, ship updates instantly" /></a>

<div align="center">
  <p><b>Capgo</b>: push fixes to your Capacitor users in minutes, build signed iOS and Android apps without a Mac, and roll back in one click.</p>
  <h2><a href="https://capgo.app/register/?ref=plugin_video_player">➡️ Get started for free</a></h2>
  <p>14-day free trial</p>
</div>

> 🤖 **Building with an AI coding agent?** Install [Capgo skills](https://capgo.app/skills/?ref=plugin_video_player) so Claude Code, Codex, Cursor, Copilot, or Gemini CLI know how to install and use `@capgo/capacitor-video-player` in your Capacitor app: `npx skills add Cap-go/capgo-skills`. Then ask your agent: *"Add @capgo/capacitor-video-player to my Capacitor app and wire it up."* [Agent setup guides](https://capgo.app/agents/?ref=plugin_video_player) · [Hosted MCP](https://capgo.app/docs/ai/mcp/?ref=plugin_video_player)

<p align="center">
  <img src="https://raw.githubusercontent.com/Cap-go/capacitor-video-player/main/assets/github-social-preview.png" alt="@capgo/capacitor-video-player for Capacitor apps" width="300" />
</p>

## Built and maintained with AI

We build, improve and fix our plugins with heavy use of AI, so issues usually get fixed in under a day and pull requests get feedback the same day. A human still reviews, tests and merges 50+ pull requests daily.

- Most plugin issues get a fix pull request the same day, often within a couple of hours, and are usually resolved in one to two days.
- Every pull request goes through our AI review system, usually within minutes.
- Our AI pre-checks tests, code review, conventions and security, then a human reviews, tests and merges.
- A human, Martin, reviews, tests and merges 50+ pull requests every day.
- In the last 90 days, 95% of plugin issues were resolved.

[Learn more about how we build with AI](https://capgo.app/docs/plugins/ai-engineering/)

## Key features

- **Foldable ready**: tested on iPhone Duo. See [Foldables, tablets and split screen](#foldables-tablets-and-split-screen).
- **Players**: `initPlayer()` creates a player for a URL, with `play()`, `pause()` and `stopAllPlayers()`.
- **Playback control**: `setCurrentTime()`, `setVolume()`, `setMuted()` and `setRate()`, with matching getters.
- **Subtitles**: one or more subtitle tracks with language options.
- **Native extras**: picture in picture, background mode, loop on end and Chromecast casting.
- **Controller**: `showController()` and `isControllerIsFullyVisible()` for the native controls.
- **Platforms**: iOS, Android and Web. Web also supports an embedded player mode.

## Documentation

Read the full [Capacitor Video Player plugin documentation](https://capgo.app/docs/plugins/video-player/) on the Capgo docs, or start with the [Capacitor Video Player getting started guide](https://capgo.app/docs/plugins/video-player/getting-started/).

<a id="compatibility"></a>

## Capacitor version compatibility

| Plugin version | Capacitor compatibility | Maintained |
| -------------- | ----------------------- | ---------- |
| v10.\*.\* | v9.\*.\* | ✅ |
| v9.\*.\* | v8.\*.\* | On demand |
| v8.\*.\* | v8.\*.\* | On demand |
| v7.\*.\*       | v7.\*.\*                | On demand   |
| v6.\*.\*       | v6.\*.\*                | ❌          |
| v5.\*.\*       | v5.\*.\*                | ❌          |

> **Note:** Use the plugin version that matches your Capacitor installation in the table above (plugin v10 for Capacitor 9). Only the latest major version is actively maintained.

Moving an existing app to Capacitor 9? Plugin v10 is the release that targets Capacitor 9 (v9 releases declare `@capacitor/core >=8.0.0`), so read [Migrating to Capacitor 9 (plugin v10)](#migrating-from-v8-to-v9) before you run the install command.

### iOS minimum version

This plugin targets **iOS 16.0** or later in its CocoaPods spec and Swift Package Manager manifest. Google Cast SDK **4.8.6** (bundled for iOS Chromecast) also requires iOS 16. Set `IPHONEOS_DEPLOYMENT_TARGET` to at least **16.0** in your Xcode project before `pod install` or SPM resolution. Capacitor 8 app templates may still default to iOS 15; raise the deployment target when you update to a release that ships Cast SDK 4.8.6.

## Foldables, tablets and split screen

On iOS and Android, the video, the player controls and the overlay buttons re-lay out when the device folds or unfolds, and playback continues. On the web, the fullscreen overlay is sized when the player starts.

- **iPhone Duo**: tested on the iPhone Duo simulator (iOS 27.2) on the folded cover screen, the unfolded inner screen, and through a live fold and unfold.
- **Android foldables (Galaxy Z Fold, Pixel Fold), tablets and multi-window**: while the resize mode is automatic, it is recomputed from the current window on every configuration change: FIT on portrait and near-square windows such as an unfolded screen, FILL on wide landscape windows. Once the user picks a resize mode, that choice is kept.

<a id="install"></a>

## Install the Capacitor Video Player plugin

You can use our AI-Assisted Setup to install the plugin. Add the Capgo skills to your AI tool using the following command:

```bash
npx skills add https://github.com/cap-go/capacitor-skills --skill capacitor-plugins
```

Then use the following prompt:

```text
Use the `capacitor-plugins` skill from `cap-go/capacitor-skills` to install the `@capgo/capacitor-video-player` plugin in my project.
```

If you prefer Manual Setup, install the plugin by running the following commands and follow the platform-specific instructions below:

```bash
bun add @capgo/capacitor-video-player
bunx cap sync
```

Fullscreen playback works out of the box. For inline playback, turn on [Inline Native Surface Playback](#inline-native-surface-playback) in your Capacitor config.

## iOS Chromecast setup

iOS Chromecast requires **iOS 16.0+** and uses the Google Cast SDK default media receiver. When `chromecast` is enabled, the plugin adds a Cast button over the fullscreen iOS player, loads the current media on the selected receiver, and keeps plugin play/pause/seek/volume calls pointed at the active Cast session.

For Cast discovery on iOS, add local network keys to your app `Info.plist`.

```xml
<key>NSBonjourServices</key>
<array>
  <string>_googlecast._tcp</string>
  <string>_CC1AD845._googlecast._tcp</string>
</array>
<key>NSLocalNetworkUsageDescription</key>
<string>$(PRODUCT_NAME) uses the local network to discover Cast-enabled devices on your WiFi network.</string>
```

```ts
await VideoPlayer.initPlayer({
  playerId: 'fullscreen',
  mode: 'fullscreen',
  url: 'https://example.com/video.mp4',
  title: 'Video title',
  smallTitle: 'Video subtitle',
  artwork: 'https://example.com/poster.jpg',
  chromecast: true,
});
```

<a id="supported-features"></a>

## Supported features on iOS, Android and Web

| Feature                        | iOS | Android | Web |
| ------------------------------ | --- | ------- | --- |
| Fullscreen native video player | ✅  | ✅      | ❌  |
| Inline Native Surface (Mode A & Mode B) | ✅  | ✅      | ✅  |
| Embedded web video player      | ❌  | ❌      | ✅  |
| Picture in Picture             | ✅  | ✅      | ❌  |
| Subtitles                      | ✅  | ✅      | ✅  |
| DRM-protected playback         | ✅  | ✅      | ❌  |
| Chromecast sender playback     | ✅  | ✅      | ❌  |

## Inline Native Surface Playback

Turn it on in your Capacitor config, then sync. Nothing else to install or edit: the sync hook adds the native code on iOS and Android. Fullscreen-only apps leave it off and ship no extra code.

```ts
import type { CapacitorConfig } from '@capacitor/cli';
import type { VideoPlayerConfig } from '@capgo/capacitor-video-player';

const config: CapacitorConfig = {
  plugins: {
    VideoPlayer: {
      nativeSurface: true,
    } satisfies VideoPlayerConfig,
  },
};

export default config;
```

```sh
bunx cap sync
```

Upgrading from an earlier setup: set `nativeSurface: true` before you sync, and remove `@capgo/capacitor-native-surface` from your app's `package.json` unless your app uses it directly.

In addition to fullscreen playback, `@capgo/capacitor-video-player` registers both a **Mode A** GPU-to-Canvas producer (`video-player`) and a **Mode B** same-layer DRM/native view provider (`video-player-view`) with `@capgo/capacitor-native-surface`:

- **Mode A (`mode: 'canvas'`)**: Streams hardware-decoded video frames (`AVPlayer` + `AVPlayerItemVideoOutput` on iOS, `ExoPlayer` zero-copy `Surface` on Android) directly into a DOM `<canvas>`. Supports CSS `border-radius`, transforms, clipping, scrolling containers, and HTML overlays.
- **Mode B (`mode: 'same-layer'`)**: Mounts a real native `AVPlayerLayer` (iOS) or ExoPlayer `StyledPlayerView` (Android) via `NativeViewController` for FairPlay / Widevine DRM or native playback controls.

**Security note for `headers` in both inline modes.** Android sends custom headers only to the initial URL's origin (scheme, host and port). On iOS, AVFoundation's `AVURLAssetHTTPHeaderFieldsKey` can send them to every host the asset references, including redirect targets and cross-origin HLS playlists and segments. Use signed URLs for cross-origin playback. Only supply sensitive headers when the manifest, all resources and redirects stay on one trusted origin.

Calling `load()` with a different origin clears previously supplied headers. This check covers the URL you pass to `load()`. It cannot restrict the requests AVFoundation makes within that asset. Pass `{ headers: {} }` to clear headers explicitly.

```ts
import { VideoPlayerSurface } from '@capgo/capacitor-video-player';

// Mode A: GPU-to-Canvas inline playback
const canvas = document.getElementById('video-canvas') as HTMLCanvasElement;
const player = new VideoPlayerSurface(canvas, {
  mode: 'canvas',
  url: 'https://example.com/video.mp4',
  autoplay: true,
  loop: true,
});

await player.start();
await player.seek(10);
await player.setRate(1.5);
const state = await player.getState();

// Mode B: Same-layer DRM / native controls host
const container = document.getElementById('drm-video-slot') as HTMLElement;
const drmPlayer = new VideoPlayerSurface(container, {
  mode: 'same-layer',
  url: 'https://example.com/protected.m3u8',
  showControls: true,
  drm: {
    fairplay: {
      certificateUrl: 'https://example.com/fairplay.cer',
      contentKeySpcUrl: 'https://example.com/fairplay/license',
    },
    widevine: {
      certificateUrl: 'https://example.com/widevine/license',
    },
  },
});

await drmPlayer.start();
```

## Chromecast (Android)

Chromecast is supported on Android in fullscreen mode. Enable it with the `chromecast` option. When a Cast session starts, the plugin loads the same media URL on the receiver, keeps the current playback position, and routes play, pause, seek, and timeline controls through the Cast session.

```ts
await VideoPlayer.initPlayer({
  mode: 'fullscreen',
  playerId: 'main-player',
  url: 'https://example.com/video.m3u8',
  title: 'Video title',
  smallTitle: 'Optional subtitle',
  artwork: 'https://example.com/artwork.jpg',
  chromecast: true,
  showControls: true,
});
```

### Chromecast Options

| Option       | Type      | Default | Description                                                |
| ------------ | --------- | ------- | ---------------------------------------------------------- |
| `chromecast` | `boolean` | `true`  | Shows the Android Cast button and enables sender playback. |
| `title`      | `string`  | `""`    | Title shown in the sender controls and receiver metadata.  |
| `smallTitle` | `string`  | `""`    | Subtitle shown in the sender controls and metadata.        |
| `artwork`    | `string`  | `""`    | Image URL used for Cast metadata and sender Cast artwork.  |

### Requirements and Notes

- The media URL must be reachable by the Chromecast device, not only by the Android app.
- Cast support depends on the receiver app and device media support. MP4, HLS, DASH, and SmoothStreaming streams are mapped to Cast-compatible MIME types by the plugin.
- Widevine DRM metadata is forwarded to the Cast media item. DRM-protected streams may still require a receiver that supports your license server and DRM flow.
- Request headers used by the Android local player are not automatically available to the Chromecast receiver. Use public URLs, signed URLs, cookies supported by your receiver, or a custom receiver for secured media.

## Android Picture in Picture

Picture in Picture on Android requires your app activity to declare PiP support in `android/app/src/main/AndroidManifest.xml`:

```xml
<activity
  android:name=".MainActivity"
  android:supportsPictureInPicture="true"
  android:launchMode="singleTask"
  android:configChanges="orientation|keyboardHidden|keyboard|screenSize|locale|smallestScreenSize|screenLayout|uiMode|navigation|density"
  ...>
</activity>
```

`launchMode="singleTask"` and the `configChanges` flags prevent the player activity from being recreated when entering or leaving PiP.

## iOS Picture in Picture and background audio

On iOS the native player configures `AVAudioSession` for PiP and background playback when `pipEnabled` or `bkmodeEnabled` is true (both default to true). Your app still needs the right plist and capability entries:

1. In Xcode, add the **Background Modes** capability and enable **Audio, AirPlay, and Picture in Picture**.
2. In `ios/App/App/Info.plist`, include the audio background mode:

```xml
<key>UIBackgroundModes</key>
<array>
  <string>audio</string>
</array>
```

Test PiP on a physical iPhone (the Simulator does not support Picture in Picture). Setting `audioCategory: 'ambient'` respects the silent switch but silences audio on screen lock; leave it unset or use `playback` for audible background playback.

<a id="migrating-from-v8-to-v9"></a>

## Migrating to Capacitor 9 (plugin v10)

v10 of `@capgo/capacitor-video-player` targets Capacitor 9 (v9 releases target Capacitor 8). Update Capacitor and this plugin together, then sync the native projects:

```bash
npm install @capacitor/core@^9.0.0 @capacitor/cli@^9.0.0 @capacitor/ios@^9.0.0 @capacitor/android@^9.0.0 @capgo/capacitor-video-player@^10.0.0
npx cap sync
```

Capacitor 9 needs Node.js 24+, iOS 16+ (Xcode 27) and Android minSdk 26 / compileSdk 37. Follow the official [Capacitor 9 update guide](https://capacitorjs.com/docs/updating/9-0) for the app side changes.

No plugin API was removed: the JavaScript API of v10 is the same as v9.

<!-- capgo-related-plugins:start -->
## Related Capgo Plugins

### Related & complementary Capgo plugins

- [`@capgo/capacitor-ffmpeg`](https://github.com/Cap-go/capacitor-ffmpeg) ([docs](https://capgo.app/docs/plugins/ffmpeg/)) — General-purpose native video player (local files, MP4, HLS) on iOS, Android, and Web. Pairs with `capacitor-video-thumbnails` for video previews; for platform-specific players see `capacitor-mux-player`, `capacitor-ivs-player`, `capacitor-jw-player`, and `capacitor-youtube-player`.
- [`@capgo/capacitor-video-thumbnails`](https://github.com/Cap-go/capacitor-video-thumbnails) ([docs](https://capgo.app/docs/plugins/video-thumbnails/)) — Generate preview frames for videos played in `capacitor-video-player` using `capacitor-video-thumbnails`.

<!-- capgo-related-plugins:end -->

<a id="api"></a>

## Capacitor Video Player plugin API

<docgen-index>

* [`initPlayer(...)`](#initplayer)
* [`isPlaying(...)`](#isplaying)
* [`play(...)`](#play)
* [`pause(...)`](#pause)
* [`getDuration(...)`](#getduration)
* [`getCurrentTime(...)`](#getcurrenttime)
* [`setCurrentTime(...)`](#setcurrenttime)
* [`getVolume(...)`](#getvolume)
* [`setVolume(...)`](#setvolume)
* [`getMuted(...)`](#getmuted)
* [`setMuted(...)`](#setmuted)
* [`setRate(...)`](#setrate)
* [`getRate(...)`](#getrate)
* [`stopAllPlayers()`](#stopallplayers)
* [`showController()`](#showcontroller)
* [`isControllerIsFullyVisible()`](#iscontrollerisfullyvisible)
* [`exitPlayer()`](#exitplayer)
* [`hidePlayer()`](#hideplayer)
* [`showPlayer()`](#showplayer)
* [`getPluginVersion()`](#getpluginversion)
* [Interfaces](#interfaces)

</docgen-index>

<docgen-api>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->

### initPlayer(...)

```typescript
initPlayer(options: capVideoPlayerOptions) => Promise<capVideoPlayerResult>
```

Initialize a video player

| Param         | Type                                                                    |
| ------------- | ----------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideoplayeroptions">capVideoPlayerOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### isPlaying(...)

```typescript
isPlaying(options: capVideoPlayerIdOptions) => Promise<capVideoPlayerResult>
```

Return if a given playerId is playing

| Param         | Type                                                                        |
| ------------- | --------------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideoplayeridoptions">capVideoPlayerIdOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### play(...)

```typescript
play(options: capVideoPlayerIdOptions) => Promise<capVideoPlayerResult>
```

Play the current video from a given playerId

| Param         | Type                                                                        |
| ------------- | --------------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideoplayeridoptions">capVideoPlayerIdOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### pause(...)

```typescript
pause(options: capVideoPlayerIdOptions) => Promise<capVideoPlayerResult>
```

Pause the current video from a given playerId

| Param         | Type                                                                        |
| ------------- | --------------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideoplayeridoptions">capVideoPlayerIdOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### getDuration(...)

```typescript
getDuration(options: capVideoPlayerIdOptions) => Promise<capVideoPlayerResult>
```

Get the duration of the current video from a given playerId

| Param         | Type                                                                        |
| ------------- | --------------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideoplayeridoptions">capVideoPlayerIdOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### getCurrentTime(...)

```typescript
getCurrentTime(options: capVideoPlayerIdOptions) => Promise<capVideoPlayerResult>
```

Get the current time of the current video from a given playerId

| Param         | Type                                                                        |
| ------------- | --------------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideoplayeridoptions">capVideoPlayerIdOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### setCurrentTime(...)

```typescript
setCurrentTime(options: capVideoTimeOptions) => Promise<capVideoPlayerResult>
```

Set the current time to seek the current video to from a given playerId

| Param         | Type                                                                |
| ------------- | ------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideotimeoptions">capVideoTimeOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### getVolume(...)

```typescript
getVolume(options: capVideoPlayerIdOptions) => Promise<capVideoPlayerResult>
```

Get the volume of the current video from a given playerId

| Param         | Type                                                                        |
| ------------- | --------------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideoplayeridoptions">capVideoPlayerIdOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### setVolume(...)

```typescript
setVolume(options: capVideoVolumeOptions) => Promise<capVideoPlayerResult>
```

Set the volume of the current video to from a given playerId

| Param         | Type                                                                    |
| ------------- | ----------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideovolumeoptions">capVideoVolumeOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### getMuted(...)

```typescript
getMuted(options: capVideoPlayerIdOptions) => Promise<capVideoPlayerResult>
```

Get the muted of the current video from a given playerId

| Param         | Type                                                                        |
| ------------- | --------------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideoplayeridoptions">capVideoPlayerIdOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### setMuted(...)

```typescript
setMuted(options: capVideoMutedOptions) => Promise<capVideoPlayerResult>
```

Set the muted of the current video to from a given playerId

| Param         | Type                                                                  |
| ------------- | --------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideomutedoptions">capVideoMutedOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### setRate(...)

```typescript
setRate(options: capVideoRateOptions) => Promise<capVideoPlayerResult>
```

Set the rate of the current video from a given playerId

| Param         | Type                                                                |
| ------------- | ------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideorateoptions">capVideoRateOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### getRate(...)

```typescript
getRate(options: capVideoPlayerIdOptions) => Promise<capVideoPlayerResult>
```

Get the rate of the current video from a given playerId

| Param         | Type                                                                        |
| ------------- | --------------------------------------------------------------------------- |
| **`options`** | <code><a href="#capvideoplayeridoptions">capVideoPlayerIdOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### stopAllPlayers()

```typescript
stopAllPlayers() => Promise<capVideoPlayerResult>
```

Stop all players playing

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### showController()

```typescript
showController() => Promise<capVideoPlayerResult>
```

Show controller

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### isControllerIsFullyVisible()

```typescript
isControllerIsFullyVisible() => Promise<capVideoPlayerResult>
```

isControllerIsFullyVisible

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### exitPlayer()

```typescript
exitPlayer() => Promise<capVideoPlayerResult>
```

Exit player

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### hidePlayer()

```typescript
hidePlayer() => Promise<capVideoPlayerResult>
```

Hide the currently presented player UI without stopping playback (native fullscreen).

Call `showPlayer()` to show it again.

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### showPlayer()

```typescript
showPlayer() => Promise<capVideoPlayerResult>
```

Show again a previously hidden player UI (native fullscreen).

**Returns:** <code>Promise&lt;<a href="#capvideoplayerresult">capVideoPlayerResult</a>&gt;</code>

--------------------


### getPluginVersion()

```typescript
getPluginVersion() => Promise<{ version: string; }>
```

Get the native Capacitor plugin version.
On web, the implementation returns `"web"`.

**Returns:** <code>Promise&lt;{ version: string; }&gt;</code>

--------------------


### Interfaces


#### capVideoPlayerResult

| Prop          | Type                 | Description                                   |
| ------------- | -------------------- | --------------------------------------------- |
| **`result`**  | <code>boolean</code> | result set to true when successful else false |
| **`method`**  | <code>string</code>  | method name                                   |
| **`value`**   | <code>any</code>     | value returned                                |
| **`message`** | <code>string</code>  | message string                                |


#### capVideoPlayerOptions

| Prop                  | Type                                                        | Description                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| --------------------- | ----------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **`mode`**            | <code>string</code>                                         | Player mode - "fullscreen" - "embedded" (Web only)                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| **`url`**             | <code>string</code>                                         | The url of the video to play                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| **`chromecastUrl`**   | <code>string</code>                                         | Optional override URL used when casting to Chromecast (iOS, Android). This lets you cast an alternative rendition/manifest (e.g. MPEG-DASH + Widevine) while keeping the on-device playback URL unchanged (e.g. HLS + FairPlay on iOS).                                                                                                                                                                                                                                            |
| **`subtitle`**        | <code>string</code>                                         | The url of subtitle associated with the video Prefer `subtitles` when providing more than one track. Kept for backward compatibility.                                                                                                                                                                                                                                                                                                                                              |
| **`language`**        | <code>string</code>                                         | The language of subtitle see https://github.com/libyal/libfwnt/wiki/Language-Code-identifiers Prefer `subtitles` when providing more than one track. Kept for backward compatibility.                                                                                                                                                                                                                                                                                              |
| **`subtitles`**       | <code>VideoSubtitle[]</code>                                | Multiple subtitle tracks (iOS, Android). When provided, takes precedence over `subtitle` / `language`.                                                                                                                                                                                                                                                                                                                                                                             |
| **`chapters`**        | <code>VideoChapter[]</code>                                 | Chapter markers for long-form content (iOS, Android). Shown as a chapter list in the native fullscreen player; selecting a chapter seeks to `startTime`.                                                                                                                                                                                                                                                                                                                           |
| **`subtitleOptions`** | <code><a href="#subtitleoptions">SubTitleOptions</a></code> | SubTitle Options                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| **`playerId`**        | <code>string</code>                                         | Id of DIV Element parent of the player                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| **`rate`**            | <code>number</code>                                         | Initial playing rate                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| **`exitOnEnd`**       | <code>boolean</code>                                        | Exit on VideoEnd (iOS, Android) default: true                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| **`loopOnEnd`**       | <code>boolean</code>                                        | Loop on VideoEnd when exitOnEnd false (iOS, Android) default: false                                                                                                                                                                                                                                                                                                                                                                                                                |
| **`pipEnabled`**      | <code>boolean</code>                                        | Picture in Picture Enable (iOS, Android) default: true                                                                                                                                                                                                                                                                                                                                                                                                                             |
| **`bkmodeEnabled`**   | <code>boolean</code>                                        | Background Mode Enable (iOS, Android) default: true                                                                                                                                                                                                                                                                                                                                                                                                                                |
| **`audioCategory`**   | <code>'ambient' \| 'playback' \| 'moviePlayback'</code>     | iOS audio session category behavior (iOS). - "ambient": respects the iPhone silent switch - "playback": ignores the iPhone silent switch - "moviePlayback": playback optimized for video and long-form AirPlay. When omitted, the plugin resolves the category from other options: `"playback"` if `pipEnabled` or `bkmodeEnabled` is true (both default to true), otherwise `"ambient"`.                                                                                          |
| **`showControls`**    | <code>boolean</code>                                        | Show Controls Enable (iOS, Android) default: true                                                                                                                                                                                                                                                                                                                                                                                                                                  |
| **`displayMode`**     | <code>string</code>                                         | Display Mode ["all", "portrait", "landscape"] (iOS, Android) default: "all"                                                                                                                                                                                                                                                                                                                                                                                                        |
| **`componentTag`**    | <code>string</code>                                         | Component Tag or DOM Element Tag (React app)                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| **`width`**           | <code>number</code>                                         | Player Width (mode "embedded" only)                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| **`height`**          | <code>number</code>                                         | Player height (mode "embedded" only)                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| **`headers`**         | <code>{ [key: string]: string; }</code>                     | Headers for the request (iOS, Android). For inline VideoPlayerSurface playback, Android restricts headers to the initial URL's origin. On iOS, AVURLAssetHTTPHeaderFieldsKey can send them to every host the asset references, including redirects and cross-origin HLS playlists and segments. Use signed URLs instead of sensitive headers unless the manifest, all resources and redirects stay on one trusted origin. by Manuel García Marín (https://github.com/PhantomPainX) |
| **`title`**           | <code>string</code>                                         | Title shown in the player and Chromecast metadata (iOS, Android) by Manuel García Marín (https://github.com/PhantomPainX)                                                                                                                                                                                                                                                                                                                                                          |
| **`smallTitle`**      | <code>string</code>                                         | Subtitle shown below the title in the player and Chromecast metadata (iOS, Android) by Manuel García Marín (https://github.com/PhantomPainX)                                                                                                                                                                                                                                                                                                                                       |
| **`accentColor`**     | <code>string</code>                                         | ExoPlayer Progress Bar and Spinner color (Android) by Manuel García Marín (https://github.com/PhantomPainX) Must be a valid hex color code default: #FFFFFF                                                                                                                                                                                                                                                                                                                        |
| **`chromecast`**      | <code>boolean</code>                                        | Chromecast enable/disable (iOS, Android) iOS requires Google Cast SDK setup and local network Info.plist keys. by Manuel García Marín (https://github.com/PhantomPainX) default: true                                                                                                                                                                                                                                                                                              |
| **`artwork`**         | <code>string</code>                                         | Artwork url to be shown in Chromecast player (iOS, Android) by Manuel García Marín (https://github.com/PhantomPainX) default: ""                                                                                                                                                                                                                                                                                                                                                   |
| **`drm`**             | <code><a href="#drmoptions">DrmOptions</a></code>           | DRM configuration for protected content (iOS: FairPlay, Android: Widevine) When casting, Widevine's `certificateUrl` (license URL) is also forwarded to Chromecast receivers as `media.customData.laurl`.                                                                                                                                                                                                                                                                          |


#### VideoSubtitle

| Prop           | Type                | Description                                                                                       |
| -------------- | ------------------- | ------------------------------------------------------------------------------------------------- |
| **`subtitle`** | <code>string</code> | The url of the subtitle file (vtt, srt, ...)                                                      |
| **`language`** | <code>string</code> | The language of the subtitle see https://github.com/libyal/libfwnt/wiki/Language-Code-identifiers |


#### VideoChapter

| Prop            | Type                | Description                                                                                                             |
| --------------- | ------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| **`title`**     | <code>string</code> | Chapter title shown in the chapter list                                                                                 |
| **`startTime`** | <code>number</code> | Start time in seconds                                                                                                   |
| **`endTime`**   | <code>number</code> | End time in seconds (optional). Stored for future timeline markers; chapter jumps use `startTime` only in this release. |


#### SubTitleOptions

Optional styling for on-screen subtitles.

On iOS, colors and font size are applied through `AVPlayerItem`
`textStyleRules`, which Apple documents for WebVTT only. IMSC1 and other
in-manifest timed text formats are not styled through this API.
Inline WebVTT cue styles can take precedence over equivalent
`subtitleOptions` values; the plugin sets text style rules as a platform
fallback, not a guaranteed override of authored cue styling.

| Prop                  | Type                | Description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| --------------------- | ------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **`foregroundColor`** | <code>string</code> | Foreground color in RGBA. On Android, when the plugin applies subtitle styling, omitted values fall back to `rgba(255,255,255,1)`. When `subtitleOptions` is absent, embedded cue colors from the media can override that fallback. On iOS, omitted colors are not set by the plugin; the platform uses the viewer's caption appearance settings instead of fixed plugin defaults.                                                                                                                                                                                                                                                                                                                                                                                                            |
| **`backgroundColor`** | <code>string</code> | Background color in RGBA. On Android, when the plugin applies subtitle styling in fullscreen, omitted values fall back to `rgba(0,0,0,1)`. In picture-in-picture, omitted values fall back to transparent when the plugin applies its caption style (for example sidecar subtitles or non-empty `subtitleOptions` that include a color override). An empty `subtitleOptions` object alone does not select that fallback. With font-size-only options, embedded cue styles stay enabled, so authored cue backgrounds can remain visible in PiP. When `subtitleOptions` is absent, embedded cue colors from the media can override the fallback. On iOS, omitted colors are not set by the plugin; the platform uses the viewer's caption appearance settings instead of fixed plugin defaults. |
| **`fontSize`**        | <code>number</code> | Font size in CSS pixels. On Android, supplied values are rounded to the nearest integer before applying. When omitted on embedded tracks without a sidecar subtitle URI, Android uses `SubtitleView.setUserDefaultTextSize()` (the user's system caption size), not a fixed 16 px size. Sidecar subtitles still use a fixed default size when this property is omitted. On iOS, values map to AVFoundation relative size where 16 equals the system default (100%).                                                                                                                                                                                                                                                                                                                           |


#### DrmOptions

| Prop            | Type                                                                | Description                          |
| --------------- | ------------------------------------------------------------------- | ------------------------------------ |
| **`fairplay`**  | <code><a href="#fairplaydrmoptions">FairPlayDrmOptions</a></code>   | FairPlay DRM configuration (iOS)     |
| **`playready`** | <code><a href="#playreadydrmoptions">PlayreadyDrmOptions</a></code> | PlayReady DRM configuration          |
| **`widevine`**  | <code><a href="#widevinedrmoptions">WidevineDrmOptions</a></code>   | Widevine DRM configuration (Android) |


#### FairPlayDrmOptions

| Prop                   | Type                | Description                                                                                                                        |
| ---------------------- | ------------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| **`certificateUrl`**   | <code>string</code> | The URL to fetch the FairPlay certificate                                                                                          |
| **`contentKeySpcUrl`** | <code>string</code> | The URL to send the SPC and receive the CKC license (FairPlay license server URL)                                                  |
| **`assetId`**          | <code>string</code> | Optional FairPlay asset identifier used when generating the SPC. Defaults to the `skd://` content identifier from the key request. |


#### PlayreadyDrmOptions

| Prop                 | Type                | Description                            |
| -------------------- | ------------------- | -------------------------------------- |
| **`certificateUrl`** | <code>string</code> | The URL to fetch the PlayReady license |


#### WidevineDrmOptions

| Prop                 | Type                | Description                           |
| -------------------- | ------------------- | ------------------------------------- |
| **`certificateUrl`** | <code>string</code> | The URL to fetch the Widevine license |


#### capVideoPlayerIdOptions

| Prop           | Type                | Description                            |
| -------------- | ------------------- | -------------------------------------- |
| **`playerId`** | <code>string</code> | Id of DIV Element parent of the player |


#### capVideoTimeOptions

| Prop           | Type                | Description                            |
| -------------- | ------------------- | -------------------------------------- |
| **`playerId`** | <code>string</code> | Id of DIV Element parent of the player |
| **`seektime`** | <code>number</code> | Video time value you want to seek to   |


#### capVideoVolumeOptions

| Prop           | Type                | Description                            |
| -------------- | ------------------- | -------------------------------------- |
| **`playerId`** | <code>string</code> | Id of DIV Element parent of the player |
| **`volume`**   | <code>number</code> | Volume value between [0 - 1]           |


#### capVideoMutedOptions

| Prop           | Type                 | Description                            |
| -------------- | -------------------- | -------------------------------------- |
| **`playerId`** | <code>string</code>  | Id of DIV Element parent of the player |
| **`muted`**    | <code>boolean</code> | Muted value true or false              |


#### capVideoRateOptions

| Prop           | Type                | Description                            |
| -------------- | ------------------- | -------------------------------------- |
| **`playerId`** | <code>string</code> | Id of DIV Element parent of the player |
| **`rate`**     | <code>number</code> | Rate value                             |

</docgen-api>
