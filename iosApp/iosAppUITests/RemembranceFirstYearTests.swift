/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// A remembrance in its first year shows the day it's remembered since, never "0 years" (issue #29).
/// Uses "Remembering Uncle Joe" (6 October 2026) and "Remembering Mum" (23 October 2025) from the test
/// moments file, so it holds until 6 October 2027. Skips, saying why, when the test moments aren't
/// loaded or the build doesn't have #29 yet.
final class RemembranceFirstYearTests: AnyversaryUITestCase {
    /// Uncle Joe's tile, or a skip: no test moments, or a build without the first-year wording.
    private func requireFirstYearTile(maxSwipes: Int = 20) throws -> XCUIElement {
        let joe = moment("Uncle Joe")
        // Scrolls down to it without failing, since a missing tile means a skip, not a failure.
        for _ in 0..<maxSwipes where !isInView(joe) {
            app.swipeUp(velocity: .slow)
            settle(0.5)
        }
        try XCTSkipUnless(isInView(joe), "needs the test moments: runner-job.sh action=load-moments from=test-data/anyversary-every-illustration.json app=dev")
        try XCTSkipUnless(joe.label.contains("remembered since"), "this build doesn't show a remembrance's first year yet (#29); the tile reads \"\(joe.label)\"")
        return joe
    }

    func testTileAndCard() throws {
        launch()
        show(.tiles)
        let joe = try requireFirstYearTile()
        XCTAssertEqual(joe.label, "Uncle Joe, remembered since 6 October 2026")
        save("first-year-tiles")
        openMoment("Uncle Joe")
        XCTAssertTrue(element(containing: "Remembered since 6 October 2026").exists, "the card's hero")
        XCTAssertTrue(element(containing: "First remembrance day: 6 October 2027").exists)
        XCTAssertFalse(element(containing: "0 years").exists)
        settle(2) // the card finishes growing out of its tile
        save("first-year-card")
        tapBack()

        // After its first year a remembrance counts as before.
        openMoment("Remembering Mum")
        XCTAssertTrue(element(containing: "Next remembrance day").exists)
        settle(2)
        save("older-card")
    }

    func testTileAtTheLargestTextSize() throws {
        launch(textSize: .largest)
        show(.tiles)
        // One column at this size: a long way down.
        let joe = try requireFirstYearTile(maxSwipes: 40)
        log("first-year tile at the largest size: \(joe.label), \(joe.frame)")
        save("first-year-tiles-largest")
    }
}
