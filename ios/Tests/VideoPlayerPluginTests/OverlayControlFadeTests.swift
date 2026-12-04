import UIKit
import XCTest
@testable import VideoPlayerPlugin

final class OverlayControlFadeTests: XCTestCase {
    func testHidesImmediatelyWhenViewIsNotInWindow() {
        let view = UIView()

        OverlayControlFade.setVisible(false, for: view)

        XCTAssertTrue(view.isHidden)
        XCTAssertEqual(view.alpha, 0)
    }

    func testShowsImmediatelyWhenViewIsNotInWindow() {
        let view = UIView()
        view.isHidden = true
        view.alpha = 0

        OverlayControlFade.setVisible(true, for: view)

        XCTAssertFalse(view.isHidden)
        XCTAssertEqual(view.alpha, 1)
    }

    func testFadesInsteadOfSnappingWhenOnScreen() {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 100, height: 100))
        let view = UIView()
        window.addSubview(view)
        window.isHidden = false

        OverlayControlFade.setVisible(false, for: view)

        // The model alpha moves to 0 right away, but the view stays in the hierarchy
        // (not hidden) until the fade completes, and an opacity animation is running.
        XCTAssertEqual(view.alpha, 0)
        XCTAssertFalse(view.isHidden)
        XCTAssertNotNil(view.layer.animationKeys())
    }

    func testShowRetargetsRunningHide() {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 100, height: 100))
        let view = UIView()
        window.addSubview(view)
        window.isHidden = false

        OverlayControlFade.setVisible(false, for: view)
        OverlayControlFade.setVisible(true, for: view)

        let expectation = expectation(description: "fade settles")
        DispatchQueue.main.asyncAfter(deadline: .now() + OverlayControlFade.hideDuration + 0.2) {
            expectation.fulfill()
        }
        wait(for: [expectation], timeout: 2)

        XCTAssertFalse(view.isHidden)
        XCTAssertEqual(view.alpha, 1)
    }
}
