/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// The count on a moment's card: swiping its numbers between years, months and days and just the
/// days, and how that sits with swiping between moments.
///
/// The tests open the first moment that has a count to switch. Titles and dates don't matter, but
/// the deck needs a moment before and after it.
final class CountTests: AnyversaryUITestCase {
    private var showDays: XCUIElement { element("Show just days") } // moment_count_just_days
    private var showFull: XCUIElement { element("Show years, months and days") } // moment_count_years_months_days

    /// Opens the deck on a moment whose count switches, with others either side.
    private func openACount() throws -> (page: Int, count: Int) {
        launch()
        show(.tiles)
        openFirstMoment()
        try XCTSkipIf((deckPosition()?.count ?? 0) < 3, "fewer than three moments")
        while let at = deckPosition(), at.page < at.count {
            if at.page > 1, showDays.exists, showDays.isHittable { return at }
            tapDeckButton(.next)
        }
        throw XCTSkip("no moment with a count to switch")
    }

    /// Drags sideways across the numbers by `points` (left is negative), just above the dots.
    private func dragNumbers(_ points: CGFloat, velocity: XCUIGestureVelocity = .default, hold: TimeInterval = 0) {
        let dots = showDays.exists ? showDays : showFull
        let start = dots.coordinate(withNormalizedOffset: CGVector(dx: 0, dy: 0)).withOffset(CGVector(dx: points < 0 ? 280 : 30, dy: -40))
        log("drag the numbers by \(points)")
        start.press(forDuration: 0.05, thenDragTo: start.withOffset(CGVector(dx: points, dy: 0)), withVelocity: velocity, thenHoldForDuration: hold)
        settle(1)
    }

    /// There and back with the finger, staying on the same moment.
    func testSwipeTheNumbers() throws {
        let start = try openACount()
        save("count-full")
        dragNumbers(-200)
        XCTAssertTrue(showFull.exists, "the numbers didn't change to just the days")
        XCTAssertEqual(deckPosition()?.page, start.page, "the deck turned")
        save("count-days")
        dragNumbers(200)
        XCTAssertTrue(showDays.exists, "the numbers didn't change back")
        XCTAssertEqual(deckPosition()?.page, start.page, "the deck turned")
    }

    /// Slowly, for a recording: across and back, then a short swipe that settles where it was.
    func testSwipeTheNumbersSlowly() throws {
        let start = try openACount()
        dragNumbers(-230, velocity: XCUIGestureVelocity(110), hold: 0.5)
        dragNumbers(230, velocity: XCUIGestureVelocity(110), hold: 0.5)
        dragNumbers(-35, velocity: XCUIGestureVelocity(80), hold: 0.3)
        XCTAssertTrue(showDays.exists, "a short swipe didn't settle back")
        XCTAssertEqual(deckPosition()?.page, start.page)
    }

    /// At their end, the numbers leave the swipe to the deck, both ways.
    func testNumbersPassTheSwipeOnAtTheirEnd() throws {
        let start = try openACount()
        dragNumbers(-200)
        XCTAssertEqual(deckPosition()?.page, start.page)
        // Past half the page, so the deck turns however slowly the finger leaves.
        dragNumbers(-260)
        waitUntil("the next moment") { deckPosition()?.page == start.page + 1 }
        pageDeck(.previous)
        XCTAssertEqual(deckPosition()?.page, start.page)
        dragNumbers(200)
        XCTAssertTrue(showDays.exists)
        dragNumbers(260)
        waitUntil("the previous moment") { deckPosition()?.page == start.page - 1 }
    }

    /// A swipe across the illustration turns the moment and leaves the count as it was.
    func testSwipeElsewhereTurnsTheMoment() throws {
        let start = try openACount()
        pageDeck(.next)
        XCTAssertEqual(deckPosition()?.page, start.page + 1)
        pageDeck(.previous)
        XCTAssertTrue(showDays.exists)
    }

    /// The dots do the same as a swipe, for anyone who can't swipe, and the sentence follows.
    func testDotsSwitchTheCount() throws {
        _ = try openACount()
        showDays.tap()
        waitUntil("just the days") { showFull.exists }
        showFull.tap()
        waitUntil("the full date") { showDays.exists }
    }

    /// Up and down over the numbers still scrolls the card, and an edge swipe still goes back.
    func testScrollAndBackStillWorkOverTheNumbers() throws {
        _ = try openACount()
        let before = showDays.frame.minY
        let start = showDays.coordinate(withNormalizedOffset: .zero).withOffset(CGVector(dx: 100, dy: -40))
        start.press(forDuration: 0.05, thenDragTo: start.withOffset(CGVector(dx: 0, dy: -150)), withVelocity: .slow, thenHoldForDuration: 0.4)
        settle()
        XCTAssertLessThan(showDays.frame.minY, before - 60, "the card didn't scroll")
        edgeSwipeBack(.commit)
        waitUntil("home") { isOnHome }
    }

    /// Everything at the largest text, for looking at.
    func testLargestText() throws {
        launch(textSize: .largest)
        show(.tiles)
        openFirstMoment()
        // The dots are below the fold at this size, so look down each card for them.
        func look() -> Bool {
            waitQuietly(1) { showDays.exists && showDays.isHittable }
        }
        while !look() {
            save("count-largest-top")
            app.swipeUp(velocity: .slow)
            settle(0.5)
            if look() { break }
            guard let at = deckPosition(), at.page < at.count else { throw XCTSkip("no moment with a count to switch") }
            tapDeckButton(.next)
        }
        save("count-largest")
        showDays.tap()
        settle(1)
        save("count-largest-days")
    }
}
