import SwiftUI
import ComposeApp

@main
struct iOSApp: App {
    // Background tasks have to be registered before the app finishes launching
    init() {
        IosBackgroundSync.shared.register()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}