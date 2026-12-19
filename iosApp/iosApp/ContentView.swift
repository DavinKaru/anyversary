/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import ComposeApp
import SwiftUI
import UIKit

/// Hosts the shared Compose Multiplatform UI from composeApp.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        #if DEBUG
        // -StartTab tiles|timeline opens home on that tab; -OpenMoment <id> opens that moment.
        let arguments = ProcessInfo.processInfo.arguments
        func value(_ flag: String) -> String? {
            guard let index = arguments.firstIndex(of: flag), index + 1 < arguments.count else { return nil }
            return arguments[index + 1]
        }
        MainViewControllerKt.debugLaunch(startTab: value("-StartTab"), openMoment: value("-OpenMoment"))
        #endif
        return MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    #if DEBUG
    // Also opens at launch with the -ReminderTests argument, for simulators without a shake command.
    @State private var showingReminderTests = ProcessInfo.processInfo.arguments.contains("-ReminderTests") || ContentView.galleryAtLaunch
    private static let galleryAtLaunch = ProcessInfo.processInfo.arguments.contains("-IllustrationGallery")
    private var galleryAtLaunch: Bool { Self.galleryAtLaunch }
    #endif

    var body: some View {
        #if DEBUG
        app
            .onAppear {
                // Settings shows "Developer tools", which opens the same screen as a shake.
                MainViewControllerKt.enableDebugTools { showingReminderTests = true }
            }
            .onReceive(NotificationCenter.default.publisher(for: .deviceDidShake)) { _ in
                showingReminderTests = true
            }
            .sheet(isPresented: $showingReminderTests) {
                ReminderTestView(startOnGallery: galleryAtLaunch) { showingReminderTests = false }
                    .ignoresSafeArea()
                    .preferredColorScheme(.dark)
            }
        #else
        app
        #endif
    }

    private var app: some View {
        ComposeView()
            .ignoresSafeArea() // Compose draws edge to edge and handles the safe areas itself.
            .preferredColorScheme(.dark)
    }
}

#if DEBUG
// Debug builds only: Settings › Developer tools, a shake of the device (or the simulator's shake
// command), or the -ReminderTests launch argument opens the reminder test screen; -IllustrationGallery opens it on the
// illustration gallery. -StartTab tiles|timeline and -OpenMoment <id> pick where the app opens (for
// screenshots). None of this is in a release build.

/// Hosts the shared reminder test screen from composeApp.
struct ReminderTestView: UIViewControllerRepresentable {
    let startOnGallery: Bool
    let onClose: () -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        ReminderTestViewControllerKt.ReminderTestViewController(onClose: onClose, startOnGallery: startOnGallery)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

extension Notification.Name {
    static let deviceDidShake = Notification.Name("io.github.davinkaru.anyversary.deviceDidShake")
}

extension UIWindow {
    // Shakes reach the window when nothing else handles them.
    open override func motionEnded(_ motion: UIEvent.EventSubtype, with event: UIEvent?) {
        if motion == .motionShake {
            NotificationCenter.default.post(name: .deviceDidShake, object: nil)
        }
        super.motionEnded(motion, with: event)
    }
}
#endif
