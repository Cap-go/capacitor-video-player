import { Capacitor } from '@capacitor/core';
import type {
  NativeSurfaceClient,
  NativeViewController,
  NativeViewPlacement,
  SendSurfaceCommandResult,
  SurfaceTelemetry,
} from '@capgo/capacitor-native-surface';

import type { DrmOptions } from './definitions';
import { VideoPlayer } from './plugin';

/**
 * Rendering mode for {@link VideoPlayerSurface}.
 *
 * - `'canvas'` (Mode A): Streams hardware-decoded video frames directly into a DOM `<canvas>`
 *   via `@capgo/capacitor-native-surface` (`producer: 'video-player'`), supporting full CSS
 *   `border-radius`, transforms, clipping, scrolling containers, and HTML overlays.
 * - `'same-layer'` (Mode B): Mounts a genuine `AVPlayerLayer` (iOS) / ExoPlayer `StyledPlayerView`
 *   (Android) via `NativeViewController` (`viewType: 'video-player-view'`), required for FairPlay /
 *   Widevine DRM and hardware-protected video streams or native playback controls.
 */
export type VideoPlayerSurfaceMode = 'canvas' | 'same-layer';

/**
 * Scaling behavior for Mode B (`'same-layer'`) native video views and web fallbacks.
 */
export type VideoPlayerSurfaceResizeMode = 'contain' | 'cover' | 'fill';

/**
 * Playback state returned by {@link VideoPlayerSurface.getState}.
 */
export interface VideoPlayerSurfaceState {
  playing: boolean;
  currentTime: number;
  duration: number;
  volume: number;
  muted: boolean;
  rate: number;
  url: string;
  ready: boolean;
}

/**
 * Options for {@link VideoPlayerSurface.load}.
 */
export interface VideoPlayerSurfaceLoadOptions {
  /**
   * Automatically begin playback once the new URL is loaded.
   *
   * @default true
   */
  autoplay?: boolean;
  /**
   * Omit to reuse headers only within the same HTTP(S) origin. Pass {} to clear them.
   * This check covers the new URL only. On iOS, redirects and HLS resources can receive
   * headers across origins. See VideoPlayerSurfaceOptions.headers.
   */
  headers?: Record<string, string>;
}

/**
 * Configuration options for {@link VideoPlayerSurface}.
 */
export interface VideoPlayerSurfaceOptions {
  /**
   * Surface rendering mode (`'canvas'` for Mode A GPU-to-Canvas, `'same-layer'` for Mode B DRM/native view).
   * Defaults to `'same-layer'` when `drm` is provided, otherwise `'canvas'`.
   */
  mode?: VideoPlayerSurfaceMode;
  /**
   * Optional custom surface identifier.
   */
  surfaceId?: string;
  /**
   * Initial video URL to load.
   */
  url?: string;
  /**
   * Automatically start playback on `start()`.
   *
   * @default true
   */
  autoplay?: boolean;
  /**
   * Loop playback when the video reaches the end.
   *
   * @default false
   */
  loop?: boolean;
  /**
   * Start muted.
   *
   * @default false
   */
  muted?: boolean;
  /**
   * Initial audio volume (`0`..`1`).
   *
   * @default 1
   */
  volume?: number;
  /**
   * Initial playback rate (`0.1`..`4`).
   *
   * @default 1
   */
  rate?: number;
  /**
   * Show native playback controls in Mode B (`'same-layer'`) on Android and web fallback.
   *
   * @default true
   */
  showControls?: boolean;
  /**
   * Video scaling mode (`'contain'`, `'cover'`, or `'fill'`).
   *
   * @default 'contain'
   */
  resizeMode?: VideoPlayerSurfaceResizeMode;
  /**
   * Optional HTTP request headers for remote media URLs.
   * Android limits headers to the initial URL's origin. On iOS, AVFoundation can send
   * them to every host the asset references, including redirects and cross-origin HLS
   * playlists and segments. Prefer signed URLs unless all requests stay on one trusted origin.
   */
  headers?: Record<string, string>;
  /**
   * DRM configuration (iOS FairPlay / Android Widevine). Automatically uses Mode B (`'same-layer'`)
   * when `mode` is not explicitly specified.
   */
  drm?: DrmOptions;
  /**
   * Requested Mode A output width in physical pixels.
   */
  width?: number;
  /**
   * Requested Mode A output height in physical pixels.
   */
  height?: number;
  /**
   * Target FPS for Mode A `'canvas'` streaming.
   *
   * @default 60
   */
  fps?: number;
  /**
   * Target H.264 bitrate in bits/sec for Mode A `'canvas'` streaming.
   *
   * @default 12000000
   */
  bitrate?: number;
  /**
   * Prefer worker decoding for managed canvases. Caller-owned canvases stay reusable on the main thread.
   *
   * @default true
   */
  useWorker?: boolean;
  /**
   * Forward canvas pointer events to the native producer in Mode A.
   *
   * @default false
   */
  forwardInput?: boolean;
  /**
   * Automatically send resize packets on canvas CSS resize in Mode A.
   * Defaults to `false` so native video frame dimensions stay natural.
   *
   * @default false
   */
  autoResize?: boolean;
  /**
   * Placement strategy for Mode B `'same-layer'` hosting.
   *
   * @default 'same-layer'
   */
  placement?: NativeViewPlacement;
  /**
   * Optional enclosing overflow scroll container for Mode B `'same-layer'` embedding.
   */
  scrollContainer?: HTMLElement | null;
  /**
   * Additional producer/provider string options forwarded to native.
   */
  options?: Record<string, string>;
  /**
   * Called ~2x/sec with live Mode A encode/decode telemetry.
   */
  onTelemetry?: (stats: SurfaceTelemetry) => void;
  /**
   * Called on unrecoverable transport, decoder, or web playback error.
   */
  onError?: (error: Error) => void;
}

function sameMediaOrigin(previous: string, next: string): boolean {
  try {
    const source = new URL(previous);
    const target = new URL(next);
    return (
      (source.protocol === 'https:' || source.protocol === 'http:') &&
      source.protocol === target.protocol &&
      source.origin === target.origin
    );
  } catch {
    return false;
  }
}

function assertSuccess(response: { result?: boolean; message?: string }): void {
  if (response.result === false) throw new Error(response.message || 'Video player command failed');
}

function clampVolume(value: number): number {
  return Number.isFinite(value) ? Math.min(1, Math.max(0, value)) : 1;
}

function clampRate(value: number): number {
  return Number.isFinite(value) ? Math.min(4, Math.max(0.1, value)) : 1;
}

/**
 * High-level inline video playback helper powered by `@capgo/capacitor-native-surface`.
 *
 * Supports:
 * - **Mode A (`mode: 'canvas'`)**: GPU-to-Canvas inline video playback via `NativeSurfaceClient`
 *   (`producer: 'video-player'`), allowing CSS border-radius, clipping, transforms, scrolling,
 *   and HTML overlays on top of native hardware video decoding.
 * - **Mode B (`mode: 'same-layer'`)**: Hardware-protected DRM (`FairPlay` / `Widevine`) and
 *   native player view hosting via `NativeViewController` (`viewType: 'video-player-view'`).
 */
export class VideoPlayerSurface {
  public readonly mode: VideoPlayerSurfaceMode;
  public readonly surfaceId: string;
  public resolvedPlacement?: NativeViewPlacement;

  private readonly element: HTMLElement;
  private readonly options: VideoPlayerSurfaceOptions;

  private client: NativeSurfaceClient | null = null;
  private viewController: NativeViewController | null = null;
  private managedCanvas: HTMLCanvasElement | null = null;
  private webVideo: HTMLVideoElement | null = null;
  private webRaf: number | null = null;

  private lifecycle: Promise<void> = Promise.resolve();
  private _running = false;
  private _url: string;
  private _autoplay: boolean;
  private _loop: boolean;
  private _muted: boolean;
  private _volume: number;
  private _rate: number;
  private _headers?: Record<string, string>;

  constructor(element: HTMLCanvasElement | HTMLElement, options: VideoPlayerSurfaceOptions = {}) {
    this.element = element;
    this.options = options;
    this.mode = options.mode ?? (options.drm ? 'same-layer' : 'canvas');
    this.surfaceId = options.surfaceId ?? `vplayer_${Math.random().toString(36).slice(2, 10)}`;
    this._url = options.url ?? '';
    this._autoplay = options.autoplay ?? true;
    this._loop = options.loop ?? false;
    this._muted = options.muted ?? false;
    this._volume = clampVolume(options.volume ?? 1);
    this._rate = clampRate(options.rate ?? 1);
    this._headers = options.headers;
  }

  public get isRunning(): boolean {
    return this._running;
  }

  /**
   * Starts the Mode A GPU-to-Canvas video stream or mounts the Mode B native video view.
   */
  public start(): Promise<void> {
    return this.enqueue(() => this.startInternal());
  }

  private enqueue(operation: () => Promise<void>): Promise<void> {
    const result = this.lifecycle.then(operation);
    this.lifecycle = result.catch(() => undefined);
    return result;
  }

  private async startInternal(): Promise<void> {
    if (this._running) {
      return;
    }
    this._running = true;

    try {
      if (!Capacitor.isNativePlatform()) {
        await this.startWebFallback();
        return;
      }

      // Script-tag consumers provide the native-surface IIFE global.
      const runtime = globalThis as typeof globalThis & {
        capacitorNativeSurface?: {
          NativeSurfaceClient: typeof NativeSurfaceClient;
          NativeViewController: typeof NativeViewController;
        };
      };
      const surfaceRuntime = runtime.capacitorNativeSurface ?? (await import('@capgo/capacitor-native-surface'));
      const nativeOptions = this.buildNativeOptions();
      if (this.mode === 'same-layer') {
        const controller = new surfaceRuntime.NativeViewController(this.element, {
          surfaceId: this.surfaceId,
          viewType: 'video-player-view',
          placement: this.options.placement ?? 'same-layer',
          scrollContainer: this.options.scrollContainer,
          options: nativeOptions,
        });
        this.viewController = controller;
        this.resolvedPlacement = await controller.mount();
        return;
      }
      const canvas = this.resolveCanvasElement();
      const client = new surfaceRuntime.NativeSurfaceClient(canvas, {
        surfaceId: this.surfaceId,
        producer: 'video-player',
        width: this.options.width,
        height: this.options.height,
        fps: this.options.fps ?? 60,
        bitrate: this.options.bitrate ?? 12_000_000,
        alpha: false,
        useWorker: this.managedCanvas !== null && (this.options.useWorker ?? true),
        forwardInput: this.options.forwardInput ?? false,
        autoResize: this.options.autoResize ?? false,
        options: nativeOptions,
        onTelemetry: this.options.onTelemetry,
        onError: this.options.onError,
      });
      this.client = client;
      await client.start();
    } catch (error) {
      await this.stopInternal().catch(() => undefined);
      throw error;
    }
  }

  /**
   * Stops playback and tears down the active Mode A stream, Mode B native view, or web fallback.
   */
  public stop(): Promise<void> {
    return this.enqueue(() => this.stopInternal());
  }

  private async stopInternal(): Promise<void> {
    this._running = false;

    try {
      await this.client?.stop();
      await this.viewController?.unmount();
    } finally {
      this.client = null;
      this.viewController = null;
      this.resolvedPlacement = undefined;
      this.stopWebFallback();
      this.cleanupManagedCanvas();
    }
  }

  /**
   * Starts or resumes video playback.
   */
  public async play(): Promise<void> {
    if (this.client) {
      await this.client.sendCommand('play');
      return;
    }
    if (this.viewController && Capacitor.isNativePlatform()) {
      assertSuccess(await VideoPlayer.play({ playerId: this.surfaceId }));
      return;
    }
    if (this.webVideo) {
      await this.webVideo.play().catch(() => undefined);
    }
  }

  /**
   * Pauses video playback.
   */
  public async pause(): Promise<void> {
    if (this.client) {
      await this.client.sendCommand('pause');
      return;
    }
    if (this.viewController && Capacitor.isNativePlatform()) {
      assertSuccess(await VideoPlayer.pause({ playerId: this.surfaceId }));
      return;
    }
    if (this.webVideo) {
      this.webVideo.pause();
    }
  }

  /**
   * Seeks to a position in seconds.
   */
  public async seek(seconds: number): Promise<void> {
    const safeSeconds = Number.isFinite(seconds) ? Math.max(0, seconds) : 0;

    if (this.client) {
      await this.client.sendCommand('seek', { seconds: String(safeSeconds) });
      return;
    }
    if (this.viewController && Capacitor.isNativePlatform()) {
      assertSuccess(await VideoPlayer.setCurrentTime({ playerId: this.surfaceId, seektime: safeSeconds }));
      return;
    }
    if (this.webVideo) {
      this.webVideo.currentTime = safeSeconds;
    }
  }

  /**
   * Sets audio volume (`0`..`1`).
   */
  public async setVolume(volume: number): Promise<void> {
    const clamped = clampVolume(volume);
    this._volume = clamped;

    if (this.client) {
      await this.client.sendCommand('setVolume', { volume: String(clamped) });
      return;
    }
    if (this.viewController && Capacitor.isNativePlatform()) {
      assertSuccess(await VideoPlayer.setVolume({ playerId: this.surfaceId, volume: clamped }));
      return;
    }
    if (this.webVideo) {
      this.webVideo.volume = clamped;
    }
  }

  /**
   * Mutes or unmutes audio playback.
   */
  public async setMuted(muted: boolean): Promise<void> {
    const nextMuted = Boolean(muted);
    this._muted = nextMuted;

    if (this.client) {
      await this.client.sendCommand('setMuted', { muted: String(nextMuted) });
      return;
    }
    if (this.viewController && Capacitor.isNativePlatform()) {
      assertSuccess(await VideoPlayer.setMuted({ playerId: this.surfaceId, muted: nextMuted }));
      return;
    }
    if (this.webVideo) {
      this.webVideo.muted = nextMuted;
    }
  }

  /**
   * Sets playback speed (`0.1`..`4`).
   */
  public async setRate(rate: number): Promise<void> {
    const clamped = clampRate(rate);
    this._rate = clamped;

    if (this.client) {
      await this.client.sendCommand('setRate', { rate: String(clamped) });
      return;
    }
    if (this.viewController && Capacitor.isNativePlatform()) {
      assertSuccess(await VideoPlayer.setRate({ playerId: this.surfaceId, rate: clamped }));
      return;
    }
    if (this.webVideo) {
      this.webVideo.defaultPlaybackRate = clamped;
      this.webVideo.playbackRate = clamped;
    }
  }

  /**
   * Loads a new video URL into the active surface.
   */
  public load(url: string, options: VideoPlayerSurfaceLoadOptions = {}): Promise<void> {
    return this.enqueue(() => this.loadInternal(url, options));
  }

  private async loadInternal(url: string, options: VideoPlayerSurfaceLoadOptions): Promise<void> {
    const autoplay = options.autoplay ?? true;
    const headers = options.headers ?? (sameMediaOrigin(this._url, url) ? undefined : {});
    if (headers !== undefined) {
      this._headers = headers;
    }
    this._url = url;
    this._autoplay = autoplay;

    if (this.client) {
      const payload: Record<string, string> = {
        url,
        autoplay: String(autoplay),
      };
      if (headers !== undefined) {
        payload.headers = JSON.stringify(headers);
      }
      await this.client.sendCommand('load', payload);
      return;
    }

    if (this.viewController && Capacitor.isNativePlatform()) {
      await this.stopInternal();
      await this.startInternal();
      return;
    }

    if (this.webVideo) {
      this.webVideo.src = url;
      this.webVideo.load();
      if (autoplay) {
        void this.webVideo.play().catch(() => undefined);
      }
    }
  }

  /**
   * Queries the current playback state of the active surface.
   */
  public async getState(): Promise<VideoPlayerSurfaceState> {
    if (this.client) {
      const res = await this.client.sendCommand('getState');
      const data = res.result ?? {};
      return {
        playing: Boolean(data.playing),
        currentTime: typeof data.currentTime === 'number' ? data.currentTime : 0,
        duration: typeof data.duration === 'number' ? data.duration : 0,
        volume: typeof data.volume === 'number' ? data.volume : this._volume,
        muted: typeof data.muted === 'boolean' ? data.muted : this._muted,
        rate: typeof data.rate === 'number' ? data.rate : this._rate,
        url: typeof data.url === 'string' ? data.url : this._url,
        ready: Boolean(data.ready),
      };
    }

    if (this.viewController && Capacitor.isNativePlatform()) {
      const [playingRes, timeRes, durationRes, volumeRes, mutedRes, rateRes] = await Promise.all([
        VideoPlayer.isPlaying({ playerId: this.surfaceId }),
        VideoPlayer.getCurrentTime({ playerId: this.surfaceId }),
        VideoPlayer.getDuration({ playerId: this.surfaceId }),
        VideoPlayer.getVolume({ playerId: this.surfaceId }),
        VideoPlayer.getMuted({ playerId: this.surfaceId }),
        VideoPlayer.getRate({ playerId: this.surfaceId }),
      ]);
      [playingRes, timeRes, durationRes, volumeRes, mutedRes, rateRes].forEach(assertSuccess);
      const duration = typeof durationRes.value === 'number' ? durationRes.value : 0;
      return {
        playing: Boolean(playingRes.value),
        currentTime: typeof timeRes.value === 'number' ? timeRes.value : 0,
        duration,
        volume: typeof volumeRes.value === 'number' ? volumeRes.value : this._volume,
        muted: typeof mutedRes.value === 'boolean' ? mutedRes.value : this._muted,
        rate: typeof rateRes.value === 'number' ? rateRes.value : this._rate,
        url: this._url,
        ready: duration > 0 || Boolean(playingRes.value),
      };
    }

    if (this.webVideo) {
      const duration = Number.isFinite(this.webVideo.duration) ? this.webVideo.duration : 0;
      return {
        playing: !this.webVideo.paused && !this.webVideo.ended,
        currentTime: Number.isFinite(this.webVideo.currentTime) ? this.webVideo.currentTime : 0,
        duration,
        volume: this.webVideo.volume,
        muted: this.webVideo.muted,
        rate: this.webVideo.playbackRate,
        url: this._url,
        ready: this.webVideo.readyState >= 2,
      };
    }

    return {
      playing: false,
      currentTime: 0,
      duration: 0,
      volume: this._volume,
      muted: this._muted,
      rate: this._rate,
      url: this._url,
      ready: false,
    };
  }

  /**
   * Sends a raw structured command to the active Mode A `'video-player'` producer.
   */
  public async sendCommand(command: string, payload?: Record<string, string>): Promise<SendSurfaceCommandResult> {
    if (!this.client) {
      return { result: {} };
    }
    return this.client.sendCommand(command, payload);
  }

  /**
   * Requests an immediate H.264 keyframe in Mode A `'canvas'` mode.
   */
  public requestKeyFrame(): void {
    this.client?.requestKeyFrame();
  }

  /**
   * Shows or hides a Mode B `'same-layer'` native video view without destroying playback state.
   */
  public async setVisible(visible: boolean): Promise<void> {
    await this.viewController?.setVisible(visible);
  }

  /**
   * Synchronizes Mode B `'same-layer'` native video view geometry with its DOM element.
   */
  public async syncGeometry(): Promise<void> {
    await this.viewController?.syncGeometry();
  }

  private buildNativeOptions(): Record<string, string> {
    const opts: Record<string, string> = { ...(this.options.options ?? {}) };
    if (this._url) {
      opts.url = this._url;
    }
    opts.autoplay = String(this._autoplay);
    opts.loop = String(this._loop);
    opts.muted = String(this._muted);
    opts.volume = String(this._volume);
    opts.rate = String(this._rate);
    if (this.options.showControls !== undefined) {
      opts.showControls = String(this.options.showControls);
    }
    if (this.options.resizeMode) {
      opts.resizeMode = this.options.resizeMode;
    }
    if (this._headers !== undefined) {
      opts.headers = JSON.stringify(this._headers);
    }
    const fairplay = this.options.drm?.fairplay;
    if (fairplay?.certificateUrl) {
      opts.fairplayCertificateUrl = fairplay.certificateUrl;
    }
    if (fairplay?.contentKeySpcUrl) {
      opts.fairplayContentKeySpcUrl = fairplay.contentKeySpcUrl;
    }
    if (fairplay?.assetId) {
      opts.fairplayAssetId = fairplay.assetId;
    }
    const widevine = this.options.drm?.widevine;
    if (widevine?.certificateUrl) {
      opts.widevineLicenseUrl = widevine.certificateUrl;
    }
    return opts;
  }

  private resolveCanvasElement(): HTMLCanvasElement {
    if (this.element.tagName.toLowerCase() === 'canvas') {
      return this.element as HTMLCanvasElement;
    }
    const canvas = document.createElement('canvas');
    canvas.style.display = 'block';
    canvas.style.width = '100%';
    canvas.style.height = '100%';
    this.element.appendChild(canvas);
    this.managedCanvas = canvas;
    return canvas;
  }

  private cleanupManagedCanvas(): void {
    if (this.managedCanvas) {
      this.managedCanvas.remove();
      this.managedCanvas = null;
    }
  }

  private async startWebFallback(): Promise<void> {
    const video = document.createElement('video');
    video.playsInline = true;
    video.loop = this._loop;
    video.muted = this._muted;
    video.volume = this._volume;
    video.defaultPlaybackRate = this._rate;
    video.playbackRate = this._rate;
    if (this.mode === 'canvas') video.crossOrigin = 'anonymous';
    video.onerror = () => this.options.onError?.(new Error(video.error?.message || 'Video playback failed'));
    if (this._url) {
      video.src = this._url;
    }
    this.webVideo = video;

    if (this.mode === 'same-layer') {
      video.controls = this.options.showControls ?? true;
      video.style.display = 'block';
      video.style.width = '100%';
      video.style.height = '100%';
      video.style.objectFit = this.options.resizeMode ?? 'contain';
      this.element.appendChild(video);
    } else {
      const canvas = this.resolveCanvasElement();
      const draw = () => {
        if (!this._running || !this.webVideo) {
          return;
        }
        const width = this.webVideo.videoWidth || this.options.width || 640;
        const height = this.webVideo.videoHeight || this.options.height || 360;
        if (width > 0 && height > 0) {
          if (canvas.width !== width || canvas.height !== height) {
            canvas.width = width;
            canvas.height = height;
          }
          const ctx = canvas.getContext('2d');
          if (ctx && this.webVideo.readyState >= 2) {
            ctx.drawImage(this.webVideo, 0, 0, width, height);
          }
        }
        this.webRaf = requestAnimationFrame(draw);
      };
      this.webRaf = requestAnimationFrame(draw);
    }

    if (this._autoplay && this._url) {
      void video.play().catch(() => undefined);
    }
  }

  private stopWebFallback(): void {
    if (this.webRaf !== null) {
      cancelAnimationFrame(this.webRaf);
      this.webRaf = null;
    }
    if (this.webVideo) {
      this.webVideo.pause();
      this.webVideo.onerror = null;
      this.webVideo.removeAttribute('src');
      this.webVideo.load();
      this.webVideo.remove();
      this.webVideo = null;
    }
  }
}
