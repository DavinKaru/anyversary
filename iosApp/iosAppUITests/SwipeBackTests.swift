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
}
