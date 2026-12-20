/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// Opens and closes three tiles at normal speed and films each move from inside the test: screen
/// captures back to back for a second after the tap, saved as
/// `.runner/out/uitest-film-<tile>-<open|close>-<nn>-<ms>.png`. A square illustration (the gift),
/// a vehicle (the car) and the cake. Skips unless the every-illustration test set is loaded.
final class CardTransitionTests: AnyversaryUITestCase {
    func testOpenAndCloseThreeTiles() throws {
        try requireEveryIllustrationSet()
        app = XCUIApplication()
        launch(["-StartTab", "tiles"])
        show(.tiles)
        for (name, title) in [("gift", "Best present ever"), ("car", "Passed my driving test"), ("cake", "Sam's birthday")] {
            let tile = scrollIntoView(moment(title))
            settle(1.5)
            tile.tap()
            film("\(name)-open")
            if !waitQuietly(3, { isOnMoment }), isOnHome {
                // The first tap sometimes only stops the page; film the second one.
                log("\(name): the card didn't open; tapping again")
                tile.tap()
                film("\(name)-open2")
            }
            waitUntil("the card", timeout: 5) { isOnMoment }
            settle(2.5)
            let back = element(Label.backToHome).exists ? element(Label.backToHome) : element(Label.back)
            back.tap()
            film("\(name)-close")
            waitUntil("home", timeout: 5) { isOnHome }
            settle(1.5)
        }
    }

    /// Screen captures as fast as they come for `seconds`, each named with its time since the call.
    private func film(_ name: String, seconds: TimeInterval = 1.0) {
        let folder = Self.outputFolder
        try? FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        let start = Date()
        var shots: [(TimeInterval, Data)] = []
        while Date().timeIntervalSince(start) < seconds {
            let shot = XCUIScreen.main.screenshot()
            shots.append((Date().timeIntervalSince(start), shot.pngRepresentation))
        }
        for (i, (time, data)) in shots.enumerated() {
            let file = String(format: "uitest-film-%@-%02d-%04d.png", name, i, Int(time * 1000))
            try? data.write(to: folder.appendingPathComponent(file))
        }
        log("filmed \(name): \(shots.count) frames in \(seconds)s")
    }
}
