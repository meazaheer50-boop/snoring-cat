import XCTest

/// Walks through the app and saves a picture of each screen into the folder named by SHOTS.
final class ScreenTour: XCTestCase {
    let app = XCUIApplication()

    override func setUp() { continueAfterFailure = true }

    private func shot(_ name: String, wait: TimeInterval = 1.2) {
        Thread.sleep(forTimeInterval: wait)
        guard let dir = ProcessInfo.processInfo.environment["SHOTS"] else { return }
        try? XCUIScreen.main.screenshot().pngRepresentation.write(to: URL(fileURLWithPath: "\(dir)/\(name).png"))
    }

    private func find(_ text: String) -> XCUIElement {
        let exact = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@ OR identifier == %@", text, text)).firstMatch
        if exact.exists { return exact }
        return app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
    }

    @discardableResult
    private func tap(_ text: String, timeout: TimeInterval = 6) -> Bool {
        let end = Date().addingTimeInterval(timeout)
        while Date() < end {
            let e = find(text)
            if e.exists {
                // A plain tap needs the element to be "hittable", which Compose does not always report.
                e.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
                return true
            }
            Thread.sleep(forTimeInterval: 0.3)
        }
        XCTFail("Not found: \(text)")
        return false
    }

    /// Scrolls until the text is well inside the screen.
    private func scrollTo(_ text: String, tries: Int = 40) {
        let h = app.frame.height
        for _ in 0..<tries {
            let e = find(text)
            if e.exists, e.frame.height > 0, e.frame.midY > h * 0.12, e.frame.midY < h * 0.74 { return }
            let up = !e.exists || e.frame.midY > h * 0.5
            let a = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: up ? 0.7 : 0.35))
            let b = app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: up ? 0.35 : 0.7))
            // Hold at the end so the list does not glide on and move what is tapped next.
            a.press(forDuration: 0.05, thenDragTo: b, withVelocity: .fast, thenHoldForDuration: 0.3)
            Thread.sleep(forTimeInterval: 0.3)
        }
        XCTFail("Could not scroll to: \(text)")
    }

    func testTour() {
        app.launch()
        shot("00_salam", wait: 2.5)
        if !find("Got it").waitForExistence(timeout: 15) { print(app.debugDescription) }
        shot("01_welcome")
        tap("Got it")
        shot("02_today")

        scrollTo("Ayat al-Kursi")
        tap("Ayat al-Kursi")
        shot("03_ayat_al_kursi")
        tap("moreBelow")
        shot("04_ayat_al_kursi_more")
        tap("Close")

        scrollTo("SubhanAllah")
        tap("SubhanAllah")
        Thread.sleep(forTimeInterval: 1)
        for _ in 0..<5 { tap("tapCounter") }
        shot("05_counter")
        XCTAssertTrue(find("5 of 33").waitForExistence(timeout: 5), "The counter did not count")
        tap("Close")

        scrollTo("Upon waking up")
        tap("Listen and follow al")
        Thread.sleep(forTimeInterval: 1.5)
        scrollTo("Surah Al-Falaq")
        tap("Surah Al-Falaq")
        shot("06_falaq")
        tap("play")
        shot("07_falaq_playing", wait: 9)
        tap("Back")
        shot("08_mini_player")
        tap("Close player")
        shot("09_player_closed", wait: 2)
        XCTAssertFalse(find("Silk").exists)
        XCTAssertFalse(find("Close player").exists, "The player did not close")

        tap("Quran")
        shot("10_quran", wait: 3)
        scrollTo("Surah Al-Fatihah")
        tap("Surah Al-Fatihah")
        shot("11_text")
        tap("verseToggle")
        shot("12_pages_clean", wait: 2)
        tap("pageStyle")
        shot("13_pages_lined", wait: 2)
        tap("Back")

        tap("Playlist")
        shot("14_playlist")
        tap("Settings")
        shot("15_settings")
        scrollTo("Add a custom reminder")
        tap("Add a custom reminder")
        shot("16_reminder")
        tap("Cancel")
        scrollTo("Dark")
        tap("Dark")
        shot("17_settings_dark")
        tap("Today")
        shot("18_today_dark")

        // What was chosen must still be there after a restart.
        app.terminate()
        app.launch()
        shot("19_after_restart", wait: 9)
        XCTAssertFalse(find("Got it").exists, "The welcome note came back, so settings were not saved")
    }
}
