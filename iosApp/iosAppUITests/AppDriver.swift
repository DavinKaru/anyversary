/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

import XCTest

/// The labels the app gives VoiceOver, which is also how these tests find things. They come from
/// composeApp's strings.xml (English); keep them in step if those strings change.
enum Label {
    static let settings = "Settings"
    static let tiles = "Tiles"
    static let timeline = "Timeline"
    static let backToHome = "Back to home" // moment_back_home
    static let back = "Back"
    static let nextMoment = "Next moment" // moment_next
    static let previousMoment = "Previous moment" // moment_previous
    static let skip = "Skip" // onboarding_skip
    static let addMoment = "Add a moment"
}

/// An iOS text size, passed to the app at launch (the same names as Settings › Accessibility ›
/// Larger Text). `.large` is the system default.
enum TextSize: String {
    case extraSmall = "UICTContentSizeCategoryXS"
    case small = "UICTContentSizeCategoryS"
    case medium = "UICTContentSizeCategoryM"
    case large = "UICTContentSizeCategoryL"
    case extraLarge = "UICTContentSizeCategoryXL"
    case extraExtraLarge = "UICTContentSizeCategoryXXL"
    case extraExtraExtraLarge = "UICTContentSizeCategoryXXXL"
    case accessibilityMedium = "UICTContentSizeCategoryAccessibilityM"
    case accessibilityLarge = "UICTContentSizeCategoryAccessibilityL"
    case accessibilityExtraLarge = "UICTContentSizeCategoryAccessibilityXL"
    case accessibilityExtraExtraLarge = "UICTContentSizeCategoryAccessibilityXXL"
    case accessibilityExtraExtraExtraLarge = "UICTContentSizeCategoryAccessibilityXXXL"

    /// The largest size iOS offers.
    static let largest = TextSize.accessibilityExtraExtraExtraLarge
}

enum HomeTab {
    case tiles, timeline
    var label: String { self == .tiles ? Label.tiles : Label.timeline }
}

extension AnyversaryUITestCase {
    // MARK: Launch

    /// Launches the app (the build of this checkout, which the test run installed on the workers
    /// simulator) and waits for home. Skips the welcome screens if they show.
    ///
    /// - Parameters:
    ///   - arguments: launch arguments for the app, such as the debug builds' `-IllustrationGallery`.
    ///   - textSize: the text size for this launch only; the simulator's own setting is untouched.
    ///   - waitForHome: false for a launch that opens somewhere else (a debug screen, say).
    func launch(_ arguments: [String] = [], textSize: TextSize? = nil, waitForHome: Bool = true) {
        app.launchArguments = arguments
        if let textSize {
            app.launchArguments += ["-UIPreferredContentSizeCategoryName", textSize.rawValue]
        }
        log("launch \(app.launchArguments.joined(separator: " "))")
        app.launch()
        guard waitForHome else { return }
        let settings = settingsButton
        let skip = element(Label.skip)
        waitUntil("home or the welcome screens", timeout: 20) { settings.isHittable || skip.isHittable }
        skipWelcomeIfShown()
        waitUntil("home (its Settings button)", timeout: 15) { settings.isHittable }
    }

    /// The welcome screens show on a first launch, or after onboarding is reset. Skip goes home.
    /// It ignores taps until the opening animation has settled, so this taps until home shows.
    func skipWelcomeIfShown() {
        let skip = element(Label.skip)
        guard skip.exists, skip.isHittable else { return }
        log("welcome screens showing: tapping Skip")
        for _ in 0..<10 where !settingsButton.isHittable {
            if skip.exists && skip.isHittable { skip.tap() }
            settle(1)
        }
    }

    // MARK: Finding things

    /// The element VoiceOver reads as exactly `label` (a button, a tab, a heading, some text).
    func element(_ label: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label)).firstMatch
    }

    /// The first element whose label contains `text`. A tile or a timeline row reads as one, so
    /// its label holds the moment's title, its count and its next milestone.
    func element(containing text: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }

    /// A tile on Tiles, or a row on Timeline, found by its moment's title. A tile's label starts
    /// with the title ("Our wedding, 5,002, days"), so that is tried first; then any button whose
    /// label contains it (a timeline row: "5,000 days since Our wedding"). Case-sensitive.
    func moment(_ title: String) -> XCUIElement {
        let starts = app.buttons.matching(NSPredicate(format: "label == %@ OR label BEGINSWITH %@", title, title + ","))
        if starts.count > 0 { return starts.firstMatch }
        let buttons = app.buttons.matching(NSPredicate(format: "label CONTAINS %@", title))
        return buttons.count > 0 ? buttons.firstMatch : element(containing: title)
    }

    /// Labels of the buttons on screen now, top to bottom (handy to see what a test can reach).
    func visibleButtonLabels() -> [String] {
        let frame = app.frame
        return app.buttons.allElementsBoundByIndex
            .filter { $0.exists && !$0.label.isEmpty && frame.intersects($0.frame) && $0.isHittable }
            .sorted { $0.frame.minY < $1.frame.minY }
            .map(\.label)
    }

    /// Whether `element`'s middle is on screen, clear of home's header and its bottom bar. A tile
    /// below the bottom edge can still report itself hittable, so that alone isn't enough.
    func isInView(_ element: XCUIElement) -> Bool {
        guard element.exists, element.isHittable else { return false }
        let middle = element.frame.midY, height = app.frame.height
        return middle > height * 0.23 && middle < height * 0.84
    }

    /// Scrolls the page gently (up, then back down if needed) until `element` is in view.
    @discardableResult
    func scrollIntoView(_ element: XCUIElement, maxSwipes: Int = 12) -> XCUIElement {
        if isInView(element) { return element }
        for direction in [true, false] {
            for _ in 0..<maxSwipes {
                if direction { app.swipeUp(velocity: .slow) } else { app.swipeDown(velocity: .slow) }
                settle(0.5)
                if isInView(element) { return element }
            }
        }
        XCTFail("Couldn't scroll \(element) into view")
        return element
    }

    // MARK: Home

    /// Shows the Tiles or Timeline tab.
    func show(_ tab: HomeTab) {
        let button = element(tab.label)
        waitUntil("the \(tab.label) tab") { button.isHittable }
        if !button.isSelected { button.tap() }
        waitUntil("the \(tab.label) tab to be selected") { button.isSelected }
        settle()
    }

    // MARK: A moment

    /// Opens a moment from the tab showing now (scrolling to it first) and waits for its card.
    func openMoment(_ title: String) {
        let target = scrollIntoView(moment(title))
        settle(1) // a scroll still coasting takes the tap as a stop, not a tap
        log("open \(title): \(target.label)")
        target.tap()
        // Only if still on home with nothing opening: a second tap on a half-open card would land
        // on the card.
        if !waitQuietly(3, { isOnMoment }), isOnHome, target.exists, target.isHittable {
            log("the card didn't open; tapping again")
            target.tap()
        }
        waitForMoment()
    }

    /// Opens the first moment on the tab showing now that opens its card. Skips today's moments,
    /// which open their celebration instead. Returns its label.
    @discardableResult
    func openFirstMoment() -> String {
        let notMoments = [Label.settings, Label.tiles, Label.timeline, Label.addMoment]
        func candidates() -> [XCUIElement] {
            app.buttons.allElementsBoundByIndex
                .filter {
                    $0.isHittable && $0.label.contains(",") && !notMoments.contains($0.label)
                        && !$0.label.contains("Today")
                }
                .sorted { ($0.frame.minY, $0.frame.minX) < ($1.frame.minY, $1.frame.minX) }
        }
        _ = waitQuietly(10) { !candidates().isEmpty }
        guard let first = candidates().first else {
            save("no-moment")
            XCTFail("No moment on screen to open. Load some: runner-job.sh action=load-moments from=test-data/anyversary-every-illustration.json app=dev")
            return ""
        }
        let label = first.label
        log("open first moment: \(label)")
        first.tap()
        waitForMoment()
        return label
    }

    func waitForMoment() {
        waitUntil("a moment's card (its Back to home button)") { element(Label.backToHome).isHittable }
        settle()
    }

    var isOnMoment: Bool { element(Label.backToHome).exists && element(Label.backToHome).isHittable }
    /// Home's Settings button. Only a button: the Settings screen's own title reads "Settings" too.
    var settingsButton: XCUIElement {
        app.buttons.matching(NSPredicate(format: "label == %@", Label.settings)).firstMatch
    }

    var isOnHome: Bool { settingsButton.exists && settingsButton.isHittable }

    /// Taps a moment's back button and waits for home.
    func tapBack() {
        let back = element(Label.backToHome).exists ? element(Label.backToHome) : element(Label.back)
        back.tap()
        waitUntil("home after Back") { isOnHome }
        settle()
    }

    /// Where the moment deck is: (page, count) from "Moment 2 of 5", or nil when not on a moment.
    func deckPosition() -> (page: Int, count: Int)? {
        let position = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label MATCHES %@", "Moment [0-9]+ of [0-9]+")).firstMatch
        guard position.exists else { return nil }
        let numbers = position.label.split(separator: " ").compactMap { Int($0) }
        return numbers.count == 2 ? (numbers[0], numbers[1]) : nil
    }
}
