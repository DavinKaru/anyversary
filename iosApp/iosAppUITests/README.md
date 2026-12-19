# iosAppUITests: scripted taps and gestures

XCUITests that drive the app on the "Anyversary workers" simulator, so a session can open tiles,
swipe back, fling the timeline and page the deck without Davin at the simulator. Nothing here
ships in the app: it's a separate test bundle in the `iosApp` scheme's test action.

## Run a test

From your checkout or worktree root (with `run_in_background`, since the first run builds the app):

```bash
/Users/davin/pers-code/anyversary/.workspace/tools/runner-job.sh action=ui-test only=iosAppUITests/TileTests/testOpenAndClose record=open-close.mp4
```

- `only=` is `iosAppUITests`, `iosAppUITests/<Class>` or `iosAppUITests/<Class>/<testMethod>`.
- `record=` (optional) films the simulator for the whole run into `.runner/out/<file>.mp4`.
- The run builds this checkout's app and test bundle into `.runner/dd-uitest`, **installs that app
  on the workers simulator** (the last install wins, as with `ios-install`) and runs the tests there.
  The app's moments stay as they were.
- The log ends with `** TEST SUCCEEDED **` or `** TEST FAILED **`. Lines starting `UITEST:` are the
  helpers saying what they did. The result bundle is `.runner/out/uitest-<time>.xcresult`.
- A failing test saves `.runner/out/uitest-failure-<test>.png` and `.txt` (a screenshot and the
  accessibility tree at the moment it failed). `save("name")` does the same at any point.

The tests expect moments on the simulator. Load the test set once if it's empty:

```bash
/Users/davin/pers-code/anyversary/.workspace/tools/runner-job.sh action=load-moments from=test-data/anyversary-every-illustration.json app=dev
```

## Write a test

Add a Swift file here, subclass `AnyversaryUITestCase`, and add the file to the `iosAppUITests`
target in `project.pbxproj` (a `PBXFileReference`, a `PBXBuildFile`, the group and the Sources
phase, as the other files are). Start every file with the MPL header.

```swift
final class MyTests: AnyversaryUITestCase {
    func testSomething() {
        launch()                      // waits for home; skips the welcome screens if they show
        show(.tiles)
        openMoment("Our wedding")     // scrolls to it, taps, waits for the card
        pageDeck(.next)
        edgeSwipeBack(.commit)
        waitUntil("home") { isOnHome }
        save("after-swipe")           // screenshot + tree in .runner/out/
    }
}
```

## The helpers

| Helper | What it does | Example test |
|---|---|---|
| `launch(_ arguments:, textSize:, waitForHome:)` | Launches with arguments (for example `-IllustrationGallery`, or W1's `-StartTab` and `-OpenMoment` once merged) and waits for home (`waitForHome: false` for a launch that opens elsewhere) | `LaunchTests/testLaunchShowsHome` |
| `element(_:)`, `element(containing:)`, `moment(_:)` | Find by the label VoiceOver reads | all |
| `visibleButtonLabels()` | What can be tapped now, top to bottom | `LaunchTests`, `TimelineTests` |
| `show(.tiles / .timeline)` | Switch home's tab | all |
| `openMoment(_ title:)`, `openFirstMoment()` | Open a tile or timeline row, wait for the card | `TileTests` |
| `tapBack()` | The card's back button, wait for home | `TileTests/testOpenAndClose` |
| `edgeSwipeBack(.cancel / .commit, distance:, holdBeforeRelease:)` | Swipe from the left edge partway and let it return, or all the way | `SwipeBackTests` |
| `fling(up:)` | A fast fling, then waits for the page to rest | `TimelineTests/testFlingUpAndDown` |
| `drag(by:)` | A slow drag with no fling (positive moves the content up) | used by `scrollSlowlyToEnd`, `DeckTests/testScrollSlowlyToEnd` |
| `pageDeck(.next / .previous)`, `tapDeckButton(_:)`, `deckPosition()` | Page the moment deck by swipe or button; read "Moment n of m" | `DeckTests` |
| `pageDeck(_:until:)` | Page one way until a condition holds (for example a remembrance's text shows) | `DeckTests/testPageUntilFound` |
| `scrollSlowlyToEnd()` | Slow drags down a card or the timeline until it stops moving | `DeckTests/testScrollSlowlyToEnd` |
| `launch(textSize: .largest)` | Text size for this launch only (`TextSize` has every iOS size) | `TextSizeTests/testLargestTextSize` |
| `waitUntil(_:timeout:_:)`, `settle()` | Wait for a condition, or for an animation to finish | all |
| `save(_:)`, `log(_:)` | Screenshot and tree to `.runner/out/`; a `UITEST:` line in the log | all |

Reduced motion, contrast and appearance are simulator settings: set them with the runner's own
actions (`reduce-motion`, `contrast`, `appearance`) before the test.

## How things are found

The app has no test tags: tests find things by the label VoiceOver reads, which also keeps the app
accessible. Labels are in `Label` (AppDriver.swift), taken from `composeApp`'s `strings.xml`.
A tile or timeline row reads as one element, so its label holds the title, the count and the next
milestone: find it with `moment("<title>")`. When you can't find something, run
`LaunchTests/testLaunchShowsHome` and read `.runner/out/uitest-tree-*.txt`.

## Rules

- Only the "Anyversary workers" simulator. The runner never touches "Anyversary sim".
- Heavy steps go through `heavy.sh` already (the runner does it); don't run `xcodebuild` yourself.
- Keep tests short and independent: each one launches the app fresh.
