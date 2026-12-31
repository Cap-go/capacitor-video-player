import AVFoundation
import CoreMedia
import CoreVideo
import Foundation
import QuartzCore
import UIKit

#if canImport(CapgoNativeSurfaceCore)
import CapgoNativeSurfaceCore
#elseif canImport(CapgoCapacitorNativeSurface)
import CapgoCapacitorNativeSurface
#endif

#if canImport(CapgoNativeSurfaceCore) || canImport(CapgoCapacitorNativeSurface)

/// Mode A GPU-to-Canvas inline video producer (`video-player`) for `@capgo/capacitor-native-surface`.
/// Decodes video frames with `AVPlayer` + `AVPlayerItemVideoOutput` (`kCVPixelFormatType_32BGRA`)
/// and pushes `CVPixelBuffer`s directly to `NativeSurfaceSink` driven by `CADisplayLink`.
public final class VideoPlayerSurfaceProducer: NSObject, NativeSurfaceProducer {
    public let producerType = "video-player"
    public var allowsDynamicBufferSize: Bool { true }

    private let stateLock = NSLock()
    private weak var sink: NativeSurfaceSink?
    private var config: NativeSurfaceConfig?

    private static let active = NSHashTable<VideoPlayerSurfaceProducer>.weakObjects()
    private let audioSession = SurfaceAudioSession()
    private var wantsPlayback = false
    private var player: AVPlayer?
    private var playerItem: AVPlayerItem?
    private var videoOutput: AVPlayerItemVideoOutput?
    private var displayLink: CADisplayLink?
    private var endObserver: NSObjectProtocol?

    private var isStopped = false
    private var loopOnEnd = false
    private var targetRate: Float = 1.0
    private var currentVolume: Float = 1.0
    private var isMuted = false
    private var currentUrl = ""
    private var currentHeaders: [String: String]?

    public func start(config: NativeSurfaceConfig, sink: NativeSurfaceSink) throws {
        let initialUrl = config.options["url"] ?? ""
        let autoplay = (config.options["autoplay"] ?? "true").lowercased() != "false"
        let loop = Self.parseBool(config.options["loop"] ?? config.options["loopOnEnd"], defaultValue: false)
        let muted = Self.parseBool(config.options["muted"], defaultValue: false)
        let volume = Self.clampVolume(Float(config.options["volume"] ?? "") ?? 1.0)
        let rate = Self.clampRate(Float(config.options["rate"] ?? "") ?? 1.0)
        let headers = Self.parseHeaders(config.options["headers"])

        stateLock.lock()
        self.config = config
        self.sink = sink
        self.isStopped = false
        self.loopOnEnd = loop
        self.isMuted = muted
        self.currentVolume = volume
        self.targetRate = rate
        self.currentUrl = initialUrl
        self.currentHeaders = headers
        stateLock.unlock()

        DispatchQueue.main.async { [weak self] in
            guard let self = self, !self.isSessionStopped() else { return }
            Self.active.add(self)
            self.audioSession.update(muted: muted)
            self.setupPlayerOnMain(
                urlString: initialUrl,
                autoplay: autoplay,
                headers: headers,
                fps: config.fps
            )
        }
    }

    public func stop() {
        stateLock.lock()
        isStopped = true
        sink = nil
        stateLock.unlock()

        let tearDown = {
            Self.active.remove(self)
            self.wantsPlayback = false
            self.displayLink?.invalidate()
            self.displayLink = nil
            if let observer = self.endObserver {
                NotificationCenter.default.removeObserver(observer)
                self.endObserver = nil
            }
            if let output = self.videoOutput {
                self.playerItem?.remove(output)
            }
            self.player?.pause()
            self.player?.replaceCurrentItem(with: nil)
            self.videoOutput = nil
            self.playerItem = nil
            self.player = nil
            self.audioSession.release()
        }

        if Thread.isMainThread {
            tearDown()
        } else {
            DispatchQueue.main.async(execute: tearDown)
        }
    }

    public func handleCommand(_ command: String, payload: [String: String]) -> [String: Any]? {
        switch command {
        case "play":
            return handlePlayCommand()
        case "pause":
            return handlePauseCommand()
        case "seek":
            return handleSeekCommand(payload: payload)
        case "setVolume":
            return handleSetVolumeCommand(payload: payload)
        case "setMuted":
            return handleSetMutedCommand(payload: payload)
        case "setRate":
            return handleSetRateCommand(payload: payload)
        case "load":
            return handleLoadCommand(payload: payload)
        case "getState":
            return handleGetStateCommand()
        default:
            return nil
        }
    }

    // MARK: - AVPlayer + AVPlayerItemVideoOutput Setup

    private func setupPlayerOnMain(
        urlString: String,
        autoplay: Bool,
        headers: [String: String]?,
        fps: Int
    ) {
        wantsPlayback = autoplay
        player?.pause()
        detachCurrentItem()

        stateLock.lock()
        let volume = currentVolume
        let muted = isMuted
        stateLock.unlock()

        if let mediaUrl = Self.resolveMediaURL(urlString) {
            attachMediaItem(
                url: mediaUrl,
                headers: headers,
                autoplay: autoplay
            )
        } else if player == nil {
            let emptyPlayer = AVPlayer()
            emptyPlayer.volume = volume
            emptyPlayer.isMuted = muted
            player = emptyPlayer
        }

        ensureDisplayLinkRunning(fps: fps)
    }

    private func detachCurrentItem() {
        if let observer = endObserver {
            NotificationCenter.default.removeObserver(observer)
            endObserver = nil
        }
        if let existingOutput = videoOutput {
            playerItem?.remove(existingOutput)
            videoOutput = nil
        }
    }

    private func attachMediaItem(
        url: URL,
        headers: [String: String]?,
        autoplay: Bool
    ) {
        stateLock.lock()
        let volume = currentVolume
        let muted = isMuted
        let rate = targetRate
        stateLock.unlock()

        let assetOptions: [String: Any]? = headers.flatMap { hdrs in
            hdrs.isEmpty ? nil : ["AVURLAssetHTTPHeaderFieldsKey": hdrs]
        }
        let asset = AVURLAsset(url: url, options: assetOptions)
        let item = AVPlayerItem(asset: asset)
        if let existingPlayer = player {
            existingPlayer.replaceCurrentItem(with: item)
        } else {
            player = AVPlayer(playerItem: item)
        }
        playerItem = item
        // Keep raw frames off the canvas until the track orientation is known.
        Task { @MainActor [weak self, weak item] in
            let composition = await Self.orientationComposition(for: asset)
            guard let self, let item, self.playerItem === item, !self.isSessionStopped() else { return }
            item.videoComposition = composition
            let output = AVPlayerItemVideoOutput(pixelBufferAttributes: [
                kCVPixelBufferPixelFormatTypeKey as String: Int(kCVPixelFormatType_32BGRA)
            ])
            item.add(output)
            self.videoOutput = output
        }

        player?.volume = volume
        player?.isMuted = muted
        player?.actionAtItemEnd = .pause

        endObserver = NotificationCenter.default.addObserver(
            forName: .AVPlayerItemDidPlayToEndTime,
            object: item,
            queue: .main
        ) { [weak self] _ in
            self?.handlePlaybackDidEnd()
        }

        if autoplay {
            player?.play()
            player?.rate = rate
        }
    }

    private func handlePlaybackDidEnd() {
        stateLock.lock()
        let shouldLoop = loopOnEnd
        stateLock.unlock()

        guard shouldLoop, wantsPlayback, !isSessionStopped(), let player, let item = player.currentItem else { return }
        player.seek(to: .zero) { [weak self, weak item] finished in
            DispatchQueue.main.async {
                guard finished, let self, let item, self.wantsPlayback, !self.isSessionStopped(),
                      let player = self.player, player.currentItem === item else { return }
                self.stateLock.lock()
                let rate = self.targetRate
                self.stateLock.unlock()
                player.playImmediately(atRate: rate)
            }
        }
    }

    @MainActor
    static func pauseAll() {
        for producer in active.allObjects {
            producer.wantsPlayback = false
            producer.player?.pause()
        }
    }

    private func ensureDisplayLinkRunning(fps: Int) {
        if displayLink == nil {
            let link = CADisplayLink(target: self, selector: #selector(onDisplayLinkTick(_:)))
            let targetFps = Float(max(1, min(120, fps)))
            link.preferredFrameRateRange = CAFrameRateRange(
                minimum: min(30, targetFps),
                maximum: targetFps,
                preferred: targetFps
            )
            link.add(to: .main, forMode: .common)
            displayLink = link
        }
    }

    @objc private func onDisplayLinkTick(_ link: CADisplayLink) {
        guard !isSessionStopped(),
              let output = videoOutput,
              let activeSink = activeSink() else {
            return
        }

        let nextVSync = link.timestamp + link.duration
        let itemTime = output.itemTime(forHostTime: nextVSync)
        guard itemTime.isValid, output.hasNewPixelBuffer(forItemTime: itemTime) else {
            return
        }

        if let pixelBuffer = output.copyPixelBuffer(forItemTime: itemTime, itemTimeForDisplay: nil) {
            activeSink.pushPixelBuffer(pixelBuffer, presentationTimeMs: CACurrentMediaTime() * 1000.0)
        }
    }

    private func activeSink() -> NativeSurfaceSink? {
        stateLock.lock()
        defer { stateLock.unlock() }
        return sink
    }

    private func isSessionStopped() -> Bool {
        stateLock.lock()
        defer { stateLock.unlock() }
        return isStopped
    }
}

private extension VideoPlayerSurfaceProducer {
    static func orientationComposition(for asset: AVAsset) async -> AVVideoComposition? {
        guard let track = try? await asset.loadTracks(withMediaType: .video).first,
              let transform = try? await track.load(.preferredTransform), !transform.isIdentity else { return nil }
        return try? await AVVideoComposition.videoComposition(withPropertiesOf: asset)
    }
}

// MARK: - Command Handlers

private extension VideoPlayerSurfaceProducer {
    func handlePlayCommand() -> [String: Any] {
        stateLock.lock()
        let rate = targetRate
        stateLock.unlock()

        DispatchQueue.main.async { [weak self] in
            guard let self = self, !self.isSessionStopped(), let player = self.player else { return }
            self.wantsPlayback = true
            player.play()
            player.rate = rate
        }
        return [
            "playing": true,
            "rate": Double(rate)
        ]
    }

    func handlePauseCommand() -> [String: Any] {
        DispatchQueue.main.async { [weak self] in
            guard let self = self, !self.isSessionStopped() else { return }
            self.wantsPlayback = false
            self.player?.pause()
        }
        return ["playing": false]
    }

    func handleSeekCommand(payload: [String: String]) -> [String: Any] {
        let rawSeconds = payload["seconds"] ?? payload["time"] ?? payload["seektime"] ?? "0"
        let parsed = Double(rawSeconds) ?? 0
        let seconds = parsed.isFinite ? max(0, parsed) : 0

        DispatchQueue.main.async { [weak self] in
            guard let self = self, !self.isSessionStopped(), let player = self.player else { return }
            let target = CMTime(seconds: seconds, preferredTimescale: 600)
            player.seek(to: target, toleranceBefore: .zero, toleranceAfter: .zero) { [weak self] _ in
                self?.activeSink()?.requestKeyFrame()
            }
        }
        return ["seconds": seconds]
    }

    func handleSetVolumeCommand(payload: [String: String]) -> [String: Any] {
        let requested = Float(payload["volume"] ?? "") ?? 1.0
        let volume = Self.clampVolume(requested)

        stateLock.lock()
        currentVolume = volume
        stateLock.unlock()

        DispatchQueue.main.async { [weak self] in
            guard let self = self, !self.isSessionStopped() else { return }
            self.player?.volume = volume
        }
        return ["volume": Double(volume)]
    }

    func handleSetMutedCommand(payload: [String: String]) -> [String: Any] {
        let muted = Self.parseBool(payload["muted"], defaultValue: false)

        stateLock.lock()
        isMuted = muted
        stateLock.unlock()

        DispatchQueue.main.async { [weak self] in
            guard let self = self, !self.isSessionStopped() else { return }
            self.audioSession.update(muted: muted)
            self.player?.isMuted = muted
        }
        return ["muted": muted]
    }

    func handleSetRateCommand(payload: [String: String]) -> [String: Any] {
        let requested = Float(payload["rate"] ?? "") ?? 1.0
        let rate = Self.clampRate(requested)

        stateLock.lock()
        targetRate = rate
        stateLock.unlock()

        DispatchQueue.main.async { [weak self] in
            guard let self = self, !self.isSessionStopped(), let player = self.player else { return }
            if player.timeControlStatus == .playing || player.rate > 0 {
                player.rate = rate
            }
        }
        return ["rate": Double(rate)]
    }

    func handleLoadCommand(payload: [String: String]) -> [String: Any] {
        let urlString = payload["url"] ?? ""
        let autoplay = (payload["autoplay"] ?? "true").lowercased() != "false"
        let headers = Self.parseHeaders(payload["headers"])

        stateLock.lock()
        if payload["headers"] != nil || !Self.sameOrigin(currentUrl, urlString) {
            currentHeaders = headers
        }
        currentUrl = urlString
        let resolvedHeaders = currentHeaders
        let fps = config?.fps ?? 60
        stateLock.unlock()

        DispatchQueue.main.async { [weak self] in
            guard let self = self, !self.isSessionStopped() else { return }
            self.setupPlayerOnMain(
                urlString: urlString,
                autoplay: autoplay,
                headers: resolvedHeaders,
                fps: fps
            )
        }
        return [
            "url": urlString,
            "loaded": !urlString.isEmpty
        ]
    }

    func handleGetStateCommand() -> [String: Any] {
        return Self.runOnMainSync {
            self.stateLock.lock()
            let fallbackVolume = self.currentVolume
            let fallbackMuted = self.isMuted
            let fallbackRate = self.targetRate
            let url = self.currentUrl
            self.stateLock.unlock()

            guard let player = self.player else {
                return [
                    "playing": false,
                    "currentTime": 0.0,
                    "duration": 0.0,
                    "volume": Double(fallbackVolume),
                    "muted": fallbackMuted,
                    "rate": Double(fallbackRate),
                    "url": url,
                    "ready": false
                ]
            }

            let rawCurrent = CMTimeGetSeconds(player.currentTime())
            let currentTime = rawCurrent.isFinite && rawCurrent >= 0 ? rawCurrent : 0.0
            let rawDuration = player.currentItem.map { CMTimeGetSeconds($0.duration) } ?? 0.0
            let duration = rawDuration.isFinite && rawDuration >= 0 ? rawDuration : 0.0
            let playing = player.timeControlStatus == .playing || player.rate > 0
            let ready = player.currentItem?.status == .readyToPlay

            return [
                "playing": playing,
                "currentTime": currentTime,
                "duration": duration,
                "volume": Double(player.volume),
                "muted": player.isMuted,
                "rate": Double(player.rate > 0 ? player.rate : fallbackRate),
                "url": url,
                "ready": ready
            ]
        }
    }
}

// MARK: - Parsing Helpers

extension VideoPlayerSurfaceProducer {
    static func sameOrigin(_ previous: String, _ next: String) -> Bool {
        guard let source = resolveMediaURL(previous), let target = resolveMediaURL(next),
              let scheme = source.scheme?.lowercased(), scheme == "https" || scheme == "http",
              scheme == target.scheme?.lowercased(),
              let host = source.host?.lowercased(), !host.isEmpty, host == target.host?.lowercased() else {
            return false
        }
        let defaultPort = scheme == "https" ? 443 : 80
        return (source.port ?? defaultPort) == (target.port ?? defaultPort)
    }

    static func resolveMediaURL(_ raw: String) -> URL? {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }
        if let parsed = URL(string: trimmed), parsed.scheme != nil {
            return parsed
        }
        if trimmed.hasPrefix("/") {
            return URL(fileURLWithPath: trimmed)
        }
        return URL(string: trimmed)
    }

    static func parseHeaders(_ raw: String?) -> [String: String]? {
        guard let raw = raw, !raw.isEmpty, let data = raw.data(using: .utf8) else {
            return nil
        }
        guard let object = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else {
            return nil
        }
        var headers: [String: String] = [:]
        for (key, value) in object {
            headers[key] = "\(value)"
        }
        return headers
    }

    static func parseBool(_ raw: String?, defaultValue: Bool) -> Bool {
        guard let value = raw?.trimmingCharacters(in: .whitespacesAndNewlines).lowercased(),
              !value.isEmpty else {
            return defaultValue
        }
        return value == "true" || value == "1" || value == "yes"
    }

    static func clampVolume(_ value: Float) -> Float {
        guard value.isFinite else { return 1.0 }
        return min(1.0, max(0.0, value))
    }

    static func clampRate(_ value: Float) -> Float {
        guard value.isFinite else { return 1.0 }
        return min(4.0, max(0.1, value))
    }

    private static func runOnMainSync<T>(_ block: () -> T) -> T {
        if Thread.isMainThread {
            return block()
        }
        return DispatchQueue.main.sync(execute: block)
    }
}

#endif
