/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// Paging through moments on the card deck.
final class DeckTests: AnyversaryUITestCase {
    /// A swipe to the next moment and back.
    func testSwipeToNextAndBack() throws {
        launch()
        show(.tiles)
        openFirstMoment()
        let start = try XCTUnwrap(deckPosition(), "no \"Moment n of m\" on the card")
        try XCTSkipIf(start.count < 2, "only one moment to page through")
        let direction: DeckDirection = start.page < start.count ? .next : .previous
        let other = start.page + (direction == .next ? 1 : -1)
        pageDeck(direction)
        XCTAssertEqual(deckPosition()?.page, other)
        pageDeck(direction == .next ? .previous : .next)
        XCTAssertEqual(deckPosition()?.page, start.page)
    }

    /// Pages until a moment is showing (here, by its title), then back to the start.
    func testPageUntilFound() throws {
        launch()
        show(.tiles)
        openFirstMoment()
        let start = try XCTUnwrap(deckPosition())
        try XCTSkipIf(start.count < 3, "fewer than three moments")
        let target = try XCTUnwrap(
            [start.page + 2, start.page - 2].first { (1...start.count).contains($0) }
        )
        let direction: DeckDirection = target > start.page ? .next : .previous
        let turned = pageDeck(direction, until: { deckPosition()?.page == target })
        XCTAssertEqual(turned, 2)
        pageDeck(direction == .next ? .previous : .next, until: { deckPosition()?.page == start.page })
        XCTAssertEqual(deckPosition()?.page, start.page)
    }

    /// A slow scroll to the end of a moment's card, with no fling, then back home.
    func testScrollSlowlyToEnd() {
        launch()
        show(.tiles)
        openFirstMoment()
        let drags = scrollSlowlyToEnd()
        log("reached the end of the card in \(drags) drags")
        XCTAssertGreaterThan(drags, 1, "the card didn't scroll at all")
        XCTAssertLessThan(drags, 30, "the card never stopped scrolling")
        save("card-end")
        tapBack()
        XCTAssertTrue(isOnHome)
    }

    /// The Next and Previous buttons do the same.
    func testButtonsPage() throws {
        launch()
        show(.tiles)
        openFirstMoment()
        let start = try XCTUnwrap(deckPosition())
        try XCTSkipIf(start.page >= start.count, "first tile is the deck's last moment")
        tapDeckButton(.next)
        XCTAssertEqual(deckPosition()?.page, start.page + 1)
        tapDeckButton(.previous)
        XCTAssertEqual(deckPosition()?.page, start.page)
    }
}
