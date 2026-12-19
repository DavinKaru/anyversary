/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// Opening a moment from its tile and closing it with the back button.
final class TileTests: AnyversaryUITestCase {
    func testOpenAndClose() {
        launch()
        show(.tiles)
        let opened = openFirstMoment()
        XCTAssertTrue(isOnMoment, "\(opened) didn't open")
        save("tile-open")
        tapBack()
        XCTAssertTrue(isOnHome)
        XCTAssertFalse(isOnMoment)
    }

    /// The same, by the moment's title (from the test moments file).
    func testOpenByTitle() {
        launch()
        show(.tiles)
        openMoment("Our wedding")
        XCTAssertTrue(isOnMoment)
        tapBack()
        XCTAssertTrue(isOnHome)
    }
}
