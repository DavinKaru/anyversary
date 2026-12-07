/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import ComposeApp
import SwiftUI

@main
struct iOSApp: App {
    init() {
        // Start reminders and notification taps before the app finishes launching, so a tap
        // that opened the app reaches it (the delegate must be set this early).
        MainViewControllerKt.startAnyversary()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
