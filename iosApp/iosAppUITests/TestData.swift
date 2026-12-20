/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// The moments some tests need, and how to load them. Those tests skip with this message, rather than
/// fail, on a simulator without them.
extension AnyversaryUITestCase {
    static let loadEveryIllustrationSet =
        "runner-job.sh action=load-moments from=test-data/anyversary-every-illustration.json app=dev"

    /// Skips the test unless test-data/anyversary-every-illustration.json is loaded: opens its first
    /// moment and looks for its title.
    func requireEveryIllustrationSet() throws {
        app = XCUIApplication()
        launch(["-StartTab", "tiles", "-OpenMoment", "gallery-cake"], waitForHome: false)
        let loaded = waitQuietly(15) { element("Sam's birthday").exists }
        app.terminate()
        if !loaded {
            throw XCTSkip("Needs the every-illustration test set. Load it first: \(Self.loadEveryIllustrationSet)")
        }
    }
}
