/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// Launching at a text size. The simulator's own setting is left alone.
final class TextSizeTests: AnyversaryUITestCase {
    /// At the largest size the tab titles are drawn larger than at the default, and home works.
    func testLargestTextSize() {
        launch(textSize: .large)
        let normal = element(Label.tiles).frame.height
        app.terminate()

        launch(textSize: .largest)
        let largest = element(Label.tiles).frame.height
        save("text-size-largest")
        log("Tiles tab height: \(normal) at default, \(largest) at largest")
        XCTAssertGreaterThan(largest, normal, "the text size didn't reach the app")
        show(.tiles)
        XCTAssertTrue(isOnHome)
    }
}
