/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// The app is portrait only on iPhone: turning the phone leaves it upright.
final class OrientationTests: AnyversaryUITestCase {
    override func tearDownWithError() throws {
        XCUIDevice.shared.orientation = .portrait
        try super.tearDownWithError()
    }

    /// Turns the phone to each landscape side and upside down; the app's window stays taller
    /// than it is wide, and home is still showing. Saves `uitest-orientation-<side>.png`.
    func testStaysUprightWhenTurned() {
        launch()
        let window = app.windows.firstMatch
        let sides: [(UIDeviceOrientation, String)] = [
            (.landscapeLeft, "landscape-left"),
            (.landscapeRight, "landscape-right"),
            (.portraitUpsideDown, "upside-down"),
        ]
        for (orientation, name) in sides {
            XCUIDevice.shared.orientation = orientation
            settle(1.2)
            let frame = window.frame
            log("\(name): window \(Int(frame.width))x\(Int(frame.height))")
            save("orientation-\(name)")
            XCTAssertGreaterThan(frame.height, frame.width, "the app turned with the phone (\(name))")
            XCTAssertTrue(isOnHome, "home is still showing (\(name))")
        }
        XCUIDevice.shared.orientation = .portrait
        settle()
        XCTAssertGreaterThan(window.frame.height, window.frame.width)
    }
}
