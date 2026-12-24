/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// How an edge swipe ends.
enum SwipeEnd {
    /// Drag most of the way across and let go while moving: the page goes back.
    case commit
    /// Drag part of the way slowly, stop, then let go: the page returns.
    case cancel
}

enum DeckDirection { case next, previous }

extension AnyversaryUITestCase {
    /// A point on the screen, as fractions of its width and height.
    func point(_ x: CGFloat, _ y: CGFloat) -> XCUICoordinate {
        app.coordinate(withNormalizedOffset: CGVector(dx: x, dy: y))
    }

    /// Swipes back from the left edge, like a thumb on the iPhone.
    ///
    /// - Parameters:
    ///   - end: `.commit` to go back, `.cancel` to stop partway and let the page return.
    ///   - distance: how far across the screen the finger travels (a fraction of its width).
    ///     Defaults: 0.85 to commit, 0.3 to cancel.
    ///   - holdBeforeRelease: seconds the finger rests before lifting (a cancel rests, so it lifts
    ///     with no speed left). A cancel drags at 100 points a second: tried on 20 Dec, a 30% drag at
    ///     300 or faster still goes back when released, as on a real phone.
    func edgeSwipeBack(_ end: SwipeEnd, distance: CGFloat? = nil, holdBeforeRelease: TimeInterval? = nil) {
        let across = distance ?? (end == .commit ? 0.85 : 0.3)
        // Two points in from the edge, where the system's edge gesture starts.
        let start = point(0, 0.5).withOffset(CGVector(dx: 2, dy: 0))
        let finish = point(across, 0.5)
        log("edge swipe back (\(end), to \(across))")
        start.press(
            forDuration: 0.05,
            thenDragTo: finish,
            withVelocity: end == .commit ? .fast : XCUIGestureVelocity(100),
            thenHoldForDuration: holdBeforeRelease ?? (end == .commit ? 0 : 1.0)
        )
        settle()
    }

    /// Flings the page (the timeline, say) up or down with a fast swipe, and lets it come to rest.
    func fling(up: Bool, rest: TimeInterval = 2) {
        log("fling \(up ? "up" : "down")")
        if up { app.swipeUp(velocity: .fast) } else { app.swipeDown(velocity: .fast) }
        settle(rest)
    }

    /// Drags the page slowly by `fraction` of the screen's height (positive moves content up),
    /// with no fling at the end.
    func drag(by fraction: CGFloat) {
        let from = point(0.5, 0.5 + fraction / 2)
        let to = point(0.5, 0.5 - fraction / 2)
        from.press(forDuration: 0.05, thenDragTo: to, withVelocity: .slow, thenHoldForDuration: 0.4)
        settle()
    }

    /// Pages the moment deck with a horizontal swipe across the card, and waits for the new page.
    /// It swipes across the card's illustration: lower down are the numbers, which take a swipe of their own.
    func pageDeck(_ direction: DeckDirection) {
        let before = deckPosition()
        log("page deck \(direction) from \(before.map { "\($0.page) of \($0.count)" } ?? "?")")
        // Clear of the left edge, so it never starts a back swipe.
        let left = point(0.2, 0.22), right = point(0.85, 0.22)
        if direction == .next {
            right.press(forDuration: 0.05, thenDragTo: left, withVelocity: .fast, thenHoldForDuration: 0)
        } else {
            left.press(forDuration: 0.05, thenDragTo: right, withVelocity: .fast, thenHoldForDuration: 0)
        }
        if let before {
            let expected = before.page + (direction == .next ? 1 : -1)
            if (1...before.count).contains(expected) {
                waitUntil("deck page \(expected)") { deckPosition()?.page == expected }
            }
        }
        settle()
    }

    /// Pages the deck one way until `found` holds (say, a remembrance's text is on screen), at most
    /// `maxPages` times. Returns how many pages it turned, or nil if it never found it.
    @discardableResult
    func pageDeck(_ direction: DeckDirection, until found: () -> Bool, maxPages: Int = 80) -> Int? {
        var turned = 0
        while !found() {
            guard turned < maxPages, let at = deckPosition(),
                  direction == .next ? at.page < at.count : at.page > 1 else { return nil }
            pageDeck(direction)
            turned += 1
        }
        return turned
    }

    /// Drags slowly down the page (no fling) until it stops moving, for a page that scrolls, such
    /// as a moment's card or the timeline. Returns the number of drags.
    @discardableResult
    func scrollSlowlyToEnd(step: CGFloat = 0.35, maxDrags: Int = 30) -> Int {
        var last = screenSignature()
        for drags in 1...maxDrags {
            drag(by: step)
            let now = screenSignature()
            if now == last { return drags }
            last = now
        }
        return maxDrags
    }

    /// What's on screen and where (texts and buttons, by label and position): equal before and
    /// after a gesture means nothing moved.
    func screenSignature() -> String {
        (app.staticTexts.allElementsBoundByIndex + app.buttons.allElementsBoundByIndex)
            .map { "\($0.label)@\(Int($0.frame.minX)),\(Int($0.frame.minY))" }
            .joined(separator: "|")
    }

    /// Pages the deck with its Next or Previous button instead of a swipe.
    func tapDeckButton(_ direction: DeckDirection) {
        element(direction == .next ? Label.nextMoment : Label.previousMoment).tap()
        settle()
    }
}
