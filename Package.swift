// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "CapgoCapacitorVideoPlayer",
    platforms: [.iOS(.v16)],
    products: [
        .library(
            name: "CapgoCapacitorVideoPlayer",
            targets: ["VideoPlayerPlugin"])
    ],
    dependencies: [
        .package(url: "https://github.com/ionic-team/capacitor.git", from: "9.0.0"),
        .package(url: "https://github.com/SRGSSR/google-cast-sdk.git", exact: "4.8.6"),
        .package(url: "https://github.com/Cap-go/capacitor-native-surface.git", from: "9.1.0"), // native-surface (configured by sync hook)
    ],
    targets: [
        .target(
            name: "VideoPlayerPlugin",
            dependencies: [
                .product(name: "Capacitor", package: "capacitor"),
                .product(name: "GoogleCast", package: "google-cast-sdk"),
                .product(name: "CapgoNativeSurfaceCore", package: "capacitor-native-surface"), // native-surface (configured by sync hook)
                .product(name: "CapgoCapacitorNativeSurface", package: "capacitor-native-surface"), // native-surface (configured by sync hook)
            ],
            path: "ios/Sources/VideoPlayerPlugin"),
        .testTarget(
            name: "VideoPlayerPluginTests",
            dependencies: ["VideoPlayerPlugin"],
            path: "ios/Tests/VideoPlayerPluginTests")
    ]
)
