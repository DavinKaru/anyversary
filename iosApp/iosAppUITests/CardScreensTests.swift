/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// Every illustration on the real moment card, at the default and the largest text size: opens
/// each moment of test-data/anyversary-every-illustration.json and saves
/// `.runner/out/uitest-card-<size>-<id>.png` once its Gentle motion has settled. Skips when that
/// test set isn't loaded.
final class CardScreensTests: AnyversaryUITestCase {
    static let moments: [(id: String, kind: String, title: String)] = [
        ("gallery-cake", "birthday", "Sam's birthday"),
        ("gallery-popper", "birthday", "Office party"),
        ("gallery-balloons", "birthday", "Mia's birthday"),
        ("gallery-gift", "birthday", "Best present ever"),
        ("gallery-glasses", "anniversary", "Our first toast"),
        ("gallery-sparkle", "other", "A very good day"),
        ("gallery-rings", "anniversary", "Our wedding"),
        ("gallery-hearts", "anniversary", "Together"),
        ("gallery-letter", "anniversary", "First love letter"),
        ("gallery-bouquet", "anniversary", "Our engagement"),
        ("gallery-highfive", "other", "Best mates"),
        ("gallery-mugs", "anniversary", "Our first coffee date"),
        ("gallery-house", "other", "Our first home"),
        ("gallery-housekeys", "other", "Got the keys"),
        ("gallery-box", "other", "Moving day"),
        ("gallery-pram", "birthday", "Leo was born"),
        ("gallery-teddy", "birthday", "Ava's first birthday"),
        ("gallery-footprints", "achieved", "First steps"),
        ("gallery-gradcap", "achieved", "Graduation"),
        ("gallery-diploma", "achieved", "Got my diploma"),
        ("gallery-briefcase", "started", "New job"),
        ("gallery-laptop", "started", "Started freelancing"),
        ("gallery-rocket", "started", "Launched the app"),
        ("gallery-deckchair", "other", "Retirement"),
        ("gallery-shoe", "started", "Started running"),
        ("gallery-dumbbell", "started", "First gym session"),
        ("gallery-bicycle", "started", "Cycling to work"),
        ("gallery-swim", "started", "Learning to swim"),
        ("gallery-lotus", "started", "Daily yoga"),
        ("gallery-sunrise", "started", "Early mornings"),
        ("gallery-freshair", "started", "Quit smoking"),
        ("gallery-keys", "started", "Learning the piano"),
        ("gallery-guitar", "started", "Learning guitar"),
        ("gallery-palette", "started", "Started painting"),
        ("gallery-book", "started", "Reading every day"),
        ("gallery-notebook", "started", "Journalling"),
        ("gallery-camera", "started", "Photography"),
        ("gallery-pot", "started", "Pottery class"),
        ("gallery-controller", "started", "First video game"),
        ("gallery-sprout", "started", "Vegetable garden"),
        ("gallery-leaf", "started", "Went vegan"),
        ("gallery-bloom", "started", "Planted the roses"),
        ("gallery-tree", "other", "Planted an oak"),
        ("gallery-paw", "other", "Adopted Biscuit"),
        ("gallery-cat", "other", "Miso came home"),
        ("gallery-dog", "other", "Rufus came home"),
        ("gallery-fishbowl", "other", "Bubbles the goldfish"),
        ("gallery-plane", "other", "Lisbon"),
        ("gallery-suitcase", "other", "Moved abroad"),
        ("gallery-globe", "other", "Around the world"),
        ("gallery-mappin", "other", "Moved to Melbourne"),
        ("gallery-van", "other", "Road trip"),
        ("gallery-campfire", "other", "First camping trip"),
        ("gallery-medal", "achieved", "My first marathon"),
        ("gallery-trophy", "achieved", "Won the league"),
        ("gallery-summit", "achieved", "Climbed Kilimanjaro"),
        ("gallery-rosette", "achieved", "Best in show"),
        ("gallery-car", "achieved", "Passed my driving test"),
        ("gallery-sprig", "remembrance", "Remembering Nana"),
        ("gallery-feather", "remembrance", "Remembering Grandad"),
        ("gallery-candle", "remembrance", "Remembering Uncle Joe"),
        ("gallery-moonstar", "remembrance", "Remembering Lily"),
        ("gallery-forgetmenot", "remembrance", "Remembering Mum"),
        ("gallery-horizon", "remembrance", "Remembering Dad"),
    ]

    func testEveryCardDefault() throws { try shootEveryCard(.large, "default") }

    func testEveryCardLargest() throws { try shootEveryCard(.largest, "largest") }

    private func shootEveryCard(_ size: TextSize, _ name: String) throws {
        try requireEveryIllustrationSet()
        var missing: [String] = []
        for moment in Self.moments {
            app = XCUIApplication()
            launch(["-StartTab", "tiles", "-OpenMoment", moment.id], textSize: size, waitForHome: false)
            let title = element(moment.title)
            if !waitQuietly(15, { title.exists }) { missing.append(moment.id) }
            // Gentle motion plays for at most five seconds after the card appears, then rests.
            settle(5.5)
            save("card-\(name)-\(moment.id)")
            app.terminate()
        }
        log("cards without their title: \(missing)")
        XCTAssertTrue(missing.isEmpty, "these cards didn't show their title: \(missing)")
    }
}
