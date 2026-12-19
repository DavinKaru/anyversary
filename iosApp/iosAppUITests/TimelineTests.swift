/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// Flinging the timeline.
final class TimelineTests: AnyversaryUITestCase {
    /// A fling up moves the timeline on, and a fling down brings it back.
    func testFlingUpAndDown() {
        launch()
        show(.timeline)
        let start = visibleButtonLabels()
        fling(up: true)
        let afterUp = visibleButtonLabels()
        XCTAssertNotEqual(start, afterUp, "a fling up didn't move the timeline")
        fling(up: false)
        let afterDown = visibleButtonLabels()
        XCTAssertNotEqual(afterUp, afterDown, "a fling down didn't move the timeline")
        XCTAssertTrue(isOnHome)
    }
}
