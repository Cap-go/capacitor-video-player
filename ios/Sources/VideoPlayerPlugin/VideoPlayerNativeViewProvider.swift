import AVFoundation
import CoreMedia
import Foundation
import UIKit

#if canImport(CapgoNativeSurfaceCore)
import CapgoNativeSurfaceCore
#elseif canImport(CapgoCapacitorNativeSurface)
import CapgoCapacitorNativeSurface
#endif

#if canImport(CapgoNativeSurfaceCore) || canImport(CapgoCapacitorNativeSurface)

/// UIView backed directly by `AVPlayerLayer` for hardware-protected (FairPlay DRM) inline video playback.
public final class VideoPlayerLayerHostView: UIView {
    override public static var layerClass: AnyClass {
        AVPlayerLayer.self
    }

    public var playerLayer: AVPlayerLayer? {
        layer as? AVPlayerLayer
    }

    override public init(frame: CGRect) {
        super.init(frame: frame)
        backgroundColor = .black
        clipsToBounds = true
        playerLayer?.videoGravity = .resizeAspect
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }
}

/// Mode B `NativeViewProvider` (`video-player-view`) hosting a genuine `AVPlayerLayer` view
/// (supporting FairPlay DRM and hardware-protected video content) via `@capgo/capacitor-native-surface`.
public final class VideoPlayerNativeViewProvider: NativeViewProvider {
    public static let shared = VideoPlayerNativeViewProvider()

    public let viewType = "video-player-view"

    private final class MountedPlayerEntry {
        let audioSession = SurfaceAudioSession()
        var wantsPlayback = false
        let player: AVPlayer
        let hostView: VideoPlayerLayerHostView
        var targetRate: Float
        var loopOnEnd: Bool
        var endObserver: NSObjectProtocol?
        var contentKeySession: AVContentKeySession?
        var fairPlayDelegate: VideoPlayerSurfaceFairPlayDelegate?

        init(
            player: AVPlayer,
            hostView: VideoPlayerLayerHostView,
            targetRate: Float,
            loopOnEnd: Bool
        ) {
            self.player = player
            self.hostView = hostView
            self.targetRate = targetRate
            self.loopOnEnd = loopOnEnd
        }
    }

    @MainActor private var activeEntries: [String: MountedPlayerEntry] = [:]

    private init() {}

    @MainActor
    public func createView(surfaceId: String, options: [String: String]) -> UIView {
        if let existing = activeEntries.removeValue(forKey: surfaceId) {
            cleanupEntry(existing)
        }

        let hostView = VideoPlayerLayerHostView(frame: .zero)
        hostView.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        hostView.playerLayer?.videoGravity = Self.parseVideoGravity(
            options["resizeMode"] ?? options["videoGravity"]
        )

        let rate = VideoPlayerSurfaceProducer.clampRate(Float(options["rate"] ?? "") ?? 1.0)
        let loop = VideoPlayerSurfaceProducer.parseBool(options["loop"] ?? options["loopOnEnd"], defaultValue: false)
        let player = AVPlayer()
        player.volume = VideoPlayerSurfaceProducer.clampVolume(Float(options["volume"] ?? "") ?? 1.0)
        player.isMuted = VideoPlayerSurfaceProducer.parseBool(options["muted"], defaultValue: false)
        player.actionAtItemEnd = .pause
        hostView.playerLayer?.player = player

        let entry = MountedPlayerEntry(player: player, hostView: hostView, targetRate: rate, loopOnEnd: loop)
        entry.audioSession.update(muted: player.isMuted)
        configureMedia(for: entry, options: options)

        activeEntries[surfaceId] = entry
        return hostView
    }

    @MainActor
    public func destroyView(surfaceId: String, view: UIView) {
        if let entry = activeEntries.removeValue(forKey: surfaceId) {
            cleanupEntry(entry)
        } else if let hostView = view as? VideoPlayerLayerHostView {
            hostView.playerLayer?.player?.pause()
            hostView.playerLayer?.player = nil
        }
    }

    @MainActor
    private func configureMedia(for entry: MountedPlayerEntry, options: [String: String]) {
        guard let mediaUrl = VideoPlayerSurfaceProducer.resolveMediaURL(options["url"] ?? "") else {
            return
        }
        let headers = VideoPlayerSurfaceProducer.parseHeaders(options["headers"])
        let assetOptions: [String: Any]? = headers.flatMap { hdrs in
            hdrs.isEmpty ? nil : ["AVURLAssetHTTPHeaderFieldsKey": hdrs]
        }
        let asset = AVURLAsset(url: mediaUrl, options: assetOptions)

        if let certUrl = options["fairplayCertificateUrl"], !certUrl.isEmpty,
           let spcUrl = options["fairplayContentKeySpcUrl"], !spcUrl.isEmpty {
            let delegate = VideoPlayerSurfaceFairPlayDelegate(
                certificateUrl: certUrl,
                contentKeySpcUrl: spcUrl,
                assetId: options["fairplayAssetId"]
            )
            let session = AVContentKeySession(keySystem: .fairPlayStreaming)
            session.setDelegate(delegate, queue: DispatchQueue.global(qos: .default))
            session.addContentKeyRecipient(asset)
            entry.contentKeySession = session
            entry.fairPlayDelegate = delegate
        }

        let item = AVPlayerItem(asset: asset)
        entry.player.replaceCurrentItem(with: item)
        entry.endObserver = NotificationCenter.default.addObserver(
            forName: .AVPlayerItemDidPlayToEndTime,
            object: item,
            queue: .main
        ) { [weak entry] _ in
            guard let entry, entry.loopOnEnd, entry.wantsPlayback, let item = entry.player.currentItem else { return }
            entry.player.seek(to: .zero) { [weak entry, weak item] finished in
                DispatchQueue.main.async {
                    guard finished, let entry, let item, entry.wantsPlayback, entry.player.currentItem === item else { return }
                    entry.player.playImmediately(atRate: entry.targetRate)
                }
            }
        }

        let autoplay = (options["autoplay"] ?? "true").lowercased() != "false"
        entry.wantsPlayback = autoplay
        if autoplay {
            entry.player.play()
            entry.player.rate = entry.targetRate
        }
    }

    @MainActor
    private func cleanupEntry(_ entry: MountedPlayerEntry) {
        if let observer = entry.endObserver {
            NotificationCenter.default.removeObserver(observer)
            entry.endObserver = nil
        }
        entry.wantsPlayback = false
        entry.player.pause()
        entry.player.replaceCurrentItem(with: nil)
        entry.audioSession.release()
        entry.hostView.playerLayer?.player = nil
        entry.contentKeySession = nil
        entry.fairPlayDelegate = nil
    }

    private static func parseVideoGravity(_ raw: String?) -> AVLayerVideoGravity {
        switch raw?.lowercased() {
        case "cover", "zoom", "resizeaspectfill":
            return .resizeAspectFill
        case "fill", "stretch", "resize":
            return .resize
        default:
            return .resizeAspect
        }
    }
}

// MARK: - Playback Controls for Mounted Mode B Views

extension VideoPlayerNativeViewProvider {
    @MainActor
    public func hasPlayer(surfaceId: String) -> Bool {
        activeEntries[surfaceId] != nil
    }

    @MainActor
    public func isPlaying(surfaceId: String) -> Bool {
        guard let player = activeEntries[surfaceId]?.player else { return false }
        return player.timeControlStatus == .playing || player.rate > 0
    }

    @MainActor
    public func play(surfaceId: String) -> Bool {
        guard let entry = activeEntries[surfaceId] else { return false }
        entry.wantsPlayback = true
        entry.player.play()
        entry.player.rate = entry.targetRate
        return true
    }

    @MainActor
    public func pause(surfaceId: String) -> Bool {
        guard let entry = activeEntries[surfaceId] else { return false }
        entry.wantsPlayback = false
        entry.player.pause()
        return true
    }

    @MainActor
    public func getDuration(surfaceId: String) -> Double {
        guard let item = activeEntries[surfaceId]?.player.currentItem else { return 0 }
        let seconds = CMTimeGetSeconds(item.duration)
        return seconds.isFinite && seconds >= 0 ? seconds : 0
    }

    @MainActor
    public func getCurrentTime(surfaceId: String) -> Double {
        guard let player = activeEntries[surfaceId]?.player else { return 0 }
        let seconds = CMTimeGetSeconds(player.currentTime())
        return seconds.isFinite && seconds >= 0 ? seconds : 0
    }

    @MainActor
    public func setCurrentTime(surfaceId: String, seconds: Double) -> Bool {
        guard let entry = activeEntries[surfaceId] else { return false }
        let safeSeconds = seconds.isFinite ? max(0, seconds) : 0
        let target = CMTime(seconds: safeSeconds, preferredTimescale: 600)
        entry.player.seek(to: target, toleranceBefore: .zero, toleranceAfter: .zero)
        return true
    }

    @MainActor
    public func getVolume(surfaceId: String) -> Float {
        activeEntries[surfaceId]?.player.volume ?? 0
    }

    @MainActor
    public func setVolume(surfaceId: String, volume: Float) -> Bool {
        guard let entry = activeEntries[surfaceId] else { return false }
        entry.player.volume = VideoPlayerSurfaceProducer.clampVolume(volume)
        return true
    }

    @MainActor
    public func getMuted(surfaceId: String) -> Bool {
        activeEntries[surfaceId]?.player.isMuted ?? false
    }

    @MainActor
    public func setMuted(surfaceId: String, muted: Bool) -> Bool {
        guard let entry = activeEntries[surfaceId] else { return false }
        entry.audioSession.update(muted: muted)
        entry.player.isMuted = muted
        return true
    }

    @MainActor
    public func getRate(surfaceId: String) -> Float {
        guard let entry = activeEntries[surfaceId] else { return 1.0 }
        return entry.player.rate > 0 ? entry.player.rate : entry.targetRate
    }

    @MainActor
    public func setRate(surfaceId: String, rate: Float) -> Bool {
        guard let entry = activeEntries[surfaceId] else { return false }
        let clamped = VideoPlayerSurfaceProducer.clampRate(rate)
        entry.targetRate = clamped
        if entry.player.timeControlStatus == .playing || entry.player.rate > 0 {
            entry.player.rate = clamped
        }
        return true
    }

    @MainActor
    public func pauseAll() {
        for entry in activeEntries.values {
            entry.wantsPlayback = false
            entry.player.pause()
        }
    }
}

#endif
