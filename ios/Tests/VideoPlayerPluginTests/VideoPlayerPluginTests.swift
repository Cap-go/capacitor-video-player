import XCTest
@testable import VideoPlayerPlugin

class VideoPlayerTests: XCTestCase {
    func testSurfaceHeaderOrigin() {
        let source = "https://media.example/video"
        XCTAssertTrue(VideoPlayerSurfaceProducer.sameOrigin(source, "https://MEDIA.example:443/next"))
        for target in ["https://cdn.example", "http://media.example", "https://media.example:8443", "file:///video", ""] {
            XCTAssertFalse(VideoPlayerSurfaceProducer.sameOrigin(source, target))
        }
    }

    func testSubtitleTrackParserPrefersSubtitlesArray() {
        let tracks = VideoSubtitleTrackParser.parse(
            from: [
                ["subtitle": "https://example.com/en.vtt", "language": "en"],
                ["subtitle": "https://example.com/fr.vtt", "language": "fr"]
            ],
            legacySubtitle: "https://example.com/legacy.vtt",
            legacyLanguage: "de"
        )

        XCTAssertEqual(tracks.count, 2)
        XCTAssertEqual(tracks[0].url, "https://example.com/en.vtt")
        XCTAssertEqual(tracks[0].language, "en")
        XCTAssertEqual(tracks[1].language, "fr")
    }

    func testExitEmissionGuardEmitsOnce() {
        var guardState = ExitEmissionGuard()
        var emitCount = 0

        guardState.emitIfNeeded { emitCount += 1 }
        guardState.emitIfNeeded { emitCount += 1 }

        XCTAssertEqual(emitCount, 1)
        XCTAssertTrue(guardState.didEmit)
    }
}
