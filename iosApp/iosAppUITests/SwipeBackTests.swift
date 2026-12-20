/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// The swipe back from the left edge of a moment's card.
final class SwipeBackTests: AnyversaryUITestCase {
    /// A short, slow swipe that stops and lets go: the card returns.
    func testPartialSwipeCancels() {
        launch()
        show(.tiles)
        openFirstMoment()
        edgeSwipeBack(.cancel)
        XCTAssertTrue(isOnMoment, "a cancelled swipe left the moment")
    }

    /// A full swipe: back home.
    func testFullSwipeGoesBack() {
        launch()
        show(.tiles)
        openFirstMoment()
        edgeSwipeBack(.commit)
        waitUntil("home after the swipe") { isOnHome }
        XCTAssertFalse(isOnMoment)
    }

    // A moment closed by a back swipe closes at the back button's pace (issue #5).

    /// The back button's close, filmed as the pace to match.
    func testButtonCloseForPace() {
        launch()
        show(.tiles)
        openFirstMoment()
        settle(1)
        log("T2B-MARK button")
        tapBack()
        XCTAssertTrue(isOnHome)
    }

    /// A quick, short flick from the edge: it commits, and the card closes at the button's pace.
    func testFastFlickBack() {
        launch()
        show(.tiles)
        openFirstMoment()
        settle(1)
        log("T2B-MARK flick")
        edgeSwipeBack(.commit, distance: 0.35)
        waitUntil("home after the flick") { isOnHome }
        XCTAssertFalse(isOnMoment)
    }

    /// A slow swipe most of the way: the card follows the finger, then lands.
    func testSlowSwipeBack() {
        launch()
        show(.tiles)
        openFirstMoment()
        settle(1)
        log("T2B-MARK slow")
        point(0, 0.5).withOffset(CGVector(dx: 2, dy: 0)).press(
            forDuration: 0.05, thenDragTo: point(0.8, 0.5), withVelocity: XCUIGestureVelocity(220), thenHoldForDuration: 0
        )
        settle()
        waitUntil("home after the slow swipe") { isOnHome }
    }

    // Swiping back from Settings to home, and one level inside Settings (issue #13).

    private func openSettings() {
        settingsButton.tap()
        waitUntil("Settings") { !isOnHome && element(containing: "Notifications").exists }
        settle(1)
    }

    /// Settings, then a full swipe back: home, and nothing of Settings left.
    func testSettingsSwipeBackToHome() {
        launch()
        openSettings()
        save("t2c-settings")
        log("T2C-MARK settings-commit")
        edgeSwipeBack(.commit)
        settle(1)
        save("t2c-after-commit")
        waitUntil("home after swiping back from Settings") { isOnHome }
    }

    /// Settings, then a short swipe that is let go: Settings stays.
    func testSettingsSwipeBackCancels() {
        launch()
        openSettings()
        log("T2C-MARK settings-cancel")
        edgeSwipeBack(.cancel)
        settle(1)
        save("t2c-after-cancel")
        XCTAssertFalse(isOnHome, "a cancelled swipe left Settings")
    }

    /// Settings, then one level in (Notifications), then swipe back: Settings; again: home.
    func testSettingsOneLevelThenHome() {
        launch()
        openSettings()
        let row = element(containing: "Time, heads-ups")
        XCTAssertTrue(row.exists, "no Notifications row")
        row.tap()
        settle(1)
        save("t2c-notifications")
        log("T2C-MARK inner-commit")
        edgeSwipeBack(.commit)
        settle(1)
        save("t2c-back-in-settings")
        XCTAssertFalse(isOnHome, "one swipe from inside Settings went all the way home")
        log("T2C-MARK settings-commit-2")
        edgeSwipeBack(.commit)
        settle(1)
        save("t2c-home")
        waitUntil("home after the second swipe") { isOnHome }
    }

    /// Settings, back home by swipe, then Settings again and a second swipe: home again (issue #13).
    func testSettingsSwipeBackTwice() {
        launch()
        openSettings()
        edgeSwipeBack(.commit)
        settle(1)
        waitUntil("home after the first swipe from Settings") { isOnHome }
        openSettings()
        log("T2C-MARK second-settings-swipe")
        edgeSwipeBack(.commit)
        settle(1)
        save("t2c-after-second-swipe")
        waitUntil("home after the second swipe from Settings") { isOnHome }
    }

    /// A moment closed by swipe, then Settings closed by swipe: home (issue #13).
    func testMomentSwipeThenSettingsSwipe() {
        launch()
        show(.tiles)
        openFirstMoment()
        settle(1)
        edgeSwipeBack(.commit)
        settle(1)
        waitUntil("home after the moment swipe") { isOnHome }
        openSettings()
        log("T2C-MARK settings-after-moment")
        edgeSwipeBack(.commit)
        settle(1)
        save("t2c-after-moment-then-settings")
        waitUntil("home after swiping back from Settings") { isOnHome }
    }

    /// One level inside Settings, then two swipes back as quickly as XCUITest allows (about half
    /// a second apart, so not quite inside the first one's glide): lands on home (issue #13).
    func testSettingsQuickDoubleSwipe() {
        launch()
        openSettings()
        let row = element(containing: "Time, heads-ups")
        XCTAssertTrue(row.exists, "no Notifications row")
        row.tap()
        settle(1)
        log("T2C-MARK quick-double")
        let start = point(0, 0.5).withOffset(CGVector(dx: 2, dy: 0))
        for _ in 0..<2 {
            start.press(forDuration: 0.02, thenDragTo: point(0.85, 0.5), withVelocity: .fast, thenHoldForDuration: 0)
        }
        settle(1.5)
        save("t2c-after-quick-double")
        waitUntil("home after two quick swipes") { isOnHome }
    }
}
