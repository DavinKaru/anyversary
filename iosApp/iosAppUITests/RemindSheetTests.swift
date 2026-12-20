/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// "Remind me" on a moment's card, opened, changed and closed again and again (issue #28).
///
/// It checks the sheet always closes and the card is usable after it. It can't see whether the
/// slide down was skipped: XCUITest waits about 0.4 s after each tap, so the slide is over before a
/// test can look. Record the run (`record=x.mp4`) and count the frames to see that.
final class RemindSheetTests: AnyversaryUITestCase {
    static let headline = "Would you like a heads-up?"
    static let choices = ["A day before", "No, just on the day"]

    func testOpenChangeAndCloseTwentyTimes() throws {
        launch()
        show(.tiles)
        openFirstMoment()
        let remindMe = element("Remind me")
        try XCTSkipUnless(remindMe.waitForExistence(timeout: 5), "this card has no Remind me button")
        for round in 1...20 {
            remindMe.tap()
            let heading = element(Self.headline)
            waitUntil("the Remind me sheet, round \(round)") { heading.exists && heading.isHittable }
            element(containing: Self.choices[round % 2]).tap()
            element("Done").tap()
            waitUntil("the sheet gone, round \(round)", timeout: 3) { !element(Self.headline).exists }
            waitUntil("the card again, round \(round)") { isOnMoment }
        }
        // Put the moment back as it was.
        remindMe.tap()
        waitUntil("the Remind me sheet") { element(Self.headline).isHittable }
        element(containing: Self.choices[0]).tap()
        element("Done").tap()
    }
}
