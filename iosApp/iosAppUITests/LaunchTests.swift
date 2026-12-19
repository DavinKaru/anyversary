/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// Launching, and seeing what a test can reach. Start here when writing a new test.
final class LaunchTests: AnyversaryUITestCase {
    /// Launch reaches home, both tabs can be shown, and the accessibility tree is saved as
    /// `.runner/out/uitest-tree-timeline.txt` and `uitest-tree-tiles.txt` to look things up in.
    func testLaunchShowsHome() {
        launch()
        XCTAssertTrue(isOnHome)
        show(.timeline)
        save("tree-timeline")
        log("timeline buttons: \(visibleButtonLabels())")
        show(.tiles)
        save("tree-tiles")
        log("tiles buttons: \(visibleButtonLabels())")
        XCTAssertTrue(isOnHome)
    }
}
