/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// The moment card of a birthday saved without a year (#19), at the default and the largest text
/// size: saves the card's top and its end, then taps "Add the year" and checks that moment
/// settings open with the year field focused. Uses gallery-teddy from
/// test-data/anyversary-every-illustration.json; skips when that test set isn't loaded.
final class NoYearCardTests: AnyversaryUITestCase {
    func testNoYearCardDefault() throws { try check(.large, "default") }

    func testNoYearCardLargest() throws { try check(.largest, "largest") }

    private func check(_ size: TextSize, _ name: String) throws {
        launch(["-StartTab", "tiles", "-OpenMoment", "gallery-teddy"], textSize: size, waitForHome: false)
        if !waitQuietly(15, { element("Ava's first birthday").exists }) {
            throw XCTSkip("Needs gallery-teddy from the every-illustration test set. Load it first: \(Self.loadEveryIllustrationSet)")
        }
        if !waitQuietly(3, { element(containing: "every year on 8 December").exists }) {
            throw XCTSkip("Needs the no-year moment card (#19), which isn't in this build.")
        }
        settle(5.5)
        save("noyear-\(name)-top")
        let spoken = element(containing: "every year on 8 December")
        log("spoken: \(spoken.exists ? spoken.label : "(not found)")")
        XCTAssertTrue(spoken.exists, "the card should read its date as one line")

        let add = scrollIntoView(element("Add the year"))
        // Let the scroll come to rest first: a tap while it's still moving only stops it.
        settle(2)
        save("noyear-\(name)-end")
        XCTAssertTrue(add.isHittable, "Add the year should be reachable")
        add.tap()

        // The year part of the date: "When was Ava born?, Year, YYYY" (a text view on iOS).
        let year = app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", ", Year")).firstMatch
        if !waitQuietly(4, { year.exists }) {
            log("settings didn't open on the first tap; tapping again")
            if add.exists && add.isHittable { add.tap() }
        }
        let focused = waitQuietly(6) {
            year.exists && ((year.value(forKey: "hasKeyboardFocus") as? Bool) ?? false)
        }
        settle(1)
        save("noyear-\(name)-addyear")
        log("year field exists: \(year.exists), focused: \(focused), hittable: \(year.exists && year.isHittable), keyboards: \(app.keyboards.count)")
        XCTAssertTrue(focused, "the year field should have focus")
        XCTAssertTrue(year.isHittable, "the year field should be on screen")
    }
}
