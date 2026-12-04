import UIKit

/// Shows and hides custom overlay controls (Cast, chapters) with a short opacity fade so they
/// follow AVKit's own controls instead of popping in and out.
///
/// The fade is interruptible: a new call starts from the current presentation alpha, and a hide
/// only sets `isHidden` once the view really ended at alpha 0.
enum OverlayControlFade {
    static let showDuration: TimeInterval = 0.2
    static let hideDuration: TimeInterval = 0.15

    static func setVisible(_ visible: Bool, for view: UIView?, animated: Bool = true) {
        guard let view else {
            return
        }
        let targetAlpha: CGFloat = visible ? 1 : 0
        let isAlreadyThere = view.isHidden == !visible && view.alpha == targetAlpha
        guard !isAlreadyThere else {
            return
        }

        guard animated, view.window != nil else {
            view.layer.removeAllAnimations()
            view.alpha = targetAlpha
            view.isHidden = !visible
            return
        }

        if visible && view.isHidden {
            view.alpha = 0
            view.isHidden = false
        }
        UIView.animate(
            withDuration: visible ? showDuration : hideDuration,
            delay: 0,
            options: [.beginFromCurrentState, .allowUserInteraction, .curveEaseOut],
            animations: {
                view.alpha = targetAlpha
            },
            completion: { _ in
                // A later show may have retargeted this hide; only hide if we still end at 0.
                if view.alpha == 0 {
                    view.isHidden = true
                }
            }
        )
    }
}
