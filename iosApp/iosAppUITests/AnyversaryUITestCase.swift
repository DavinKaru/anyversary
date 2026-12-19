/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// The base for every Anyversary UI test. Subclass it, call `launch()` and use the helpers in
/// AppDriver.swift and Gestures.swift. Nothing here ships in the app.
///
/// When a test fails, a screenshot and the accessibility tree are kept in the result bundle and
/// written to `.runner/out/` in the checkout the test was built from (see `save`).
class AnyversaryUITestCase: XCTestCase {
    var app: XCUIApplication!

    override func setUpWithError() throws {
        continueAfterFailure = false
        app = XCUIApplication()
    }

    override func tearDownWithError() throws {
        if let run = testRun, run.totalFailureCount > 0, app != nil, app.state == .runningForeground {
            save("failure-\(shortName)")
        }
        app?.terminate()
    }

    /// "testOpenAndClose" from "-[TileTests testOpenAndClose]".
    var shortName: String {
        name.split(separator: " ").last.map { String($0.dropLast()) } ?? "test"
    }

    // MARK: Output a session can read

    /// `<checkout>/.runner/out/`, the runner's output folder, found from this file's own path at
    /// build time. The simulator shares the Mac's file system, so the test can write there.
    static let outputFolder: URL = URL(fileURLWithPath: #filePath)
        .deletingLastPathComponent() // iosAppUITests
        .deletingLastPathComponent() // iosApp
        .deletingLastPathComponent() // checkout root
        .appendingPathComponent(".runner/out", isDirectory: true)

    /// Keeps a screenshot and the accessibility tree: in the result bundle, and as
    /// `.runner/out/uitest-<name>.png` and `uitest-<name>.txt` for sessions to read directly.
    func save(_ name: String) {
        let shot = app.screenshot()
        let image = XCTAttachment(screenshot: shot)
        image.name = name
        image.lifetime = .keepAlways
        add(image)
        let tree = app.debugDescription
        let text = XCTAttachment(string: tree)
        text.name = "\(name)-tree"
        text.lifetime = .keepAlways
        add(text)

        let folder = Self.outputFolder
        try? FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        try? shot.pngRepresentation.write(to: folder.appendingPathComponent("uitest-\(name).png"))
        try? tree.write(to: folder.appendingPathComponent("uitest-\(name).txt"), atomically: true, encoding: .utf8)
        log("saved uitest-\(name).png and uitest-\(name).txt")
    }

    /// One line in the runner's log, easy to grep: `UITEST: ...`.
    func log(_ message: String) {
        print("UITEST: \(message)")
    }

    // MARK: Waiting

    /// Waits until `condition` holds, checking every tenth of a second; fails the test with
    /// `what` if it doesn't within `timeout` seconds.
    @discardableResult
    func waitUntil(_ what: String, timeout: TimeInterval = 5, _ condition: () -> Bool) -> Bool {
        let end = Date().addingTimeInterval(timeout)
        while Date() < end {
            if condition() { return true }
            RunLoop.current.run(until: Date().addingTimeInterval(0.1))
        }
        if condition() { return true }
        XCTFail("Timed out after \(timeout)s waiting for \(what)")
        return false
    }

    /// Like `waitUntil`, but returns false instead of failing the test.
    func waitQuietly(_ timeout: TimeInterval, _ condition: () -> Bool) -> Bool {
        let end = Date().addingTimeInterval(timeout)
        while Date() < end {
            if condition() { return true }
            RunLoop.current.run(until: Date().addingTimeInterval(0.1))
        }
        return condition()
    }

    /// Lets an animation finish (springs here settle well inside a second).
    func settle(_ seconds: TimeInterval = 0.8) {
        RunLoop.current.run(until: Date().addingTimeInterval(seconds))
    }
}
