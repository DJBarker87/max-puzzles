import XCTest
import SwiftUI
import UIKit
import Combine
import Security
@testable import MaxPuzzles

@MainActor
final class MaxPuzzlesTests: XCTestCase {

    override func setUpWithError() throws {
        // Put setup code here
    }

    override func tearDownWithError() throws {
        // Put teardown code here
    }

    func testAppStateInitialization() throws {
        let appState = AppState()
        XCTAssertTrue(appState.isLoading, "App should start in loading state")
        XCTAssertTrue(appState.isGuest, "App should start in guest mode")
        XCTAssertNotNil(appState.currentUser, "A local guest should be available immediately")
        XCTAssertTrue(appState.currentUser?.isGuest == true)
    }

    func testGuestUserCreation() throws {
        let guest = User.guest()
        XCTAssertEqual(guest.displayName, "Guest")
        XCTAssertTrue(guest.isGuest)
        XCTAssertEqual(guest.coins, 0)
        XCTAssertEqual(guest.role, .child)
    }

    func testColorHexInitialization() throws {
        // Test 6-character hex
        let green = Color(hex: "22c55e")
        XCTAssertNotNil(green, "Color should be created from hex")

        // Test 3-character hex
        let shortHex = Color(hex: "fff")
        XCTAssertNotNil(shortHex, "Color should be created from 3-char hex")
    }

    func testDotToDotCatalogContainsOnlyTheAuditedDownloadedPack() throws {
        let puzzles = DotPuzzleCatalog.all
        XCTAssertEqual(DotPuzzleCatalog.downloadedReferencePuzzles.count, 84)
        XCTAssertEqual(puzzles.count, 84)
        XCTAssertEqual(Set(puzzles.map(\.id)).count, 84, "Every picture needs a durable unique ID")
        XCTAssertEqual(puzzles.map(\.id), DotPuzzleCatalog.downloadedReferencePuzzles.map(\.id))
        XCTAssertEqual(Set(DotPuzzleCatalog.availableTiers), Set(DotToDotTier.allCases))

        let referenceSheets = Set(DotPuzzleCatalog.downloadedReferencePuzzles.compactMap(\.sourceSheet))
        XCTAssertEqual(referenceSheets, ["D1/D2", "D3", "D4", "D5", "D6", "D7"])

        for puzzle in puzzles {
            XCTAssertFalse(puzzle.title.isEmpty, puzzle.id)
            XCTAssertGreaterThanOrEqual(puzzle.revealOutline.count, 3, puzzle.id)
            XCTAssertEqual(puzzle.points.count, puzzle.tier.maxNumeral, puzzle.id)
            XCTAssertEqual(
                puzzle.revealOutline,
                puzzle.points,
                "\(puzzle.id) has an exterior turn that the numbered trail cannot draw"
            )

            let artworkPoints = puzzle.guidePaths.flatMap { $0 } + puzzle.detailPaths.flatMap { $0 }
            for point in puzzle.revealOutline + puzzle.points + artworkPoints {
                XCTAssertTrue((0...1).contains(point.x), "\(puzzle.id) x=\(point.x)")
                XCTAssertTrue((0...1).contains(point.y), "\(puzzle.id) y=\(point.y)")
            }

            XCTAssertGreaterThanOrEqual(
                DotPuzzleGeometry.meaningfulChoiceCount(in: puzzle.points),
                1,
                "\(puzzle.id) needs at least one spatially plausible choice as well as numeral 1"
            )
        }

        for puzzle in DotPuzzleCatalog.downloadedReferencePuzzles {
            XCTAssertNotNil(puzzle.sourceSheet, puzzle.id)
            let art = try XCTUnwrap(puzzle.referenceArt, "\(puzzle.id) needs its downloaded worksheet art")
            XCTAssertEqual(art.columns, 5, puzzle.id)
            XCTAssertEqual(art.rows, 3, puzzle.id)
            XCTAssertTrue((0..<art.columns).contains(art.column), puzzle.id)
            XCTAssertTrue((0..<art.rows).contains(art.row), puzzle.id)
        }

        let artTiles = DotPuzzleCatalog.downloadedReferencePuzzles.compactMap { puzzle in
            puzzle.referenceArt.map { "\($0.assetName):\($0.column):\($0.row)" }
        }
        XCTAssertEqual(Set(artTiles).count, 84, "Every downloaded picture must use its own atlas tile")
    }

    func testDotCatalogueIgnoresRemovedLegacyProgress() throws {
        let currentID = try XCTUnwrap(DotPuzzleCatalog.all.first?.id)
        let sanitized = DotPuzzleCatalog.sanitizedCompletedIDs([currentID, "rocket", "unicorn"])
        XCTAssertEqual(sanitized, [currentID])
    }

    func testBumblebeeSixAndSevenReceiveSeparateReadableLabels() throws {
        let puzzle = try XCTUnwrap(
            DotPuzzleCatalog.all.first { $0.title == "Bumblebee" }
        )
        let size = CGSize(width: 512, height: 512)
        let anchors = puzzle.points.map {
            CGPoint(x: 24 + $0.x * 464, y: 24 + $0.y * 464)
        }
        let labels = DotNumberLabelLayout.positions(
            for: anchors,
            in: size,
            badgeDiameter: 36
        )

        XCTAssertEqual(labels.count, anchors.count)
        XCTAssertGreaterThan(
            hypot(labels[5].x - labels[6].x, labels[5].y - labels[6].y),
            36,
            "Bumblebee dots 6 and 7 must not cover one another"
        )
        XCTAssertEqual(
            anchors[5].x,
            24 + puzzle.points[5].x * 464,
            accuracy: 0.000_1,
            "Label layout must not mutate the true tracing anchor"
        )
    }

    func testColouringLabelHaloMakesTinyFourthRegionEasyToHit() throws {
        let puzzle = try XCTUnwrap(
            DotPuzzleCatalog.all.first { $0.title == "Mouse" }
        )
        let reference = try XCTUnwrap(puzzle.referenceArt)
        let sheet = try XCTUnwrap(puzzle.sourceSheet)
        let slot = reference.row * reference.columns + reference.column + 1
        let plan = try XCTUnwrap(
            DownloadedDotPuzzleColourArtwork.plan(sheet: sheet, slot: slot)
        )
        let fourth = try XCTUnwrap(plan.swatches.first { $0.id == 4 })
        let label = try XCTUnwrap(fourth.labelPoints.first)
        let nearbyPoint = CGPoint(x: label.x + 0.04, y: label.y)

        XCTAssertEqual(
            DotSemanticMaskHitTester.labelRegionID(
                at: nearbyPoint,
                in: plan,
                within: 0.06
            ),
            4
        )
    }

    func testEveryDownloadedPictureHasAnAuthoredSemanticColourPlan() throws {
        var maskTiles = Set<String>()
        var semanticSignatures = Set<String>()
        var planCount = 0
        var swatchCount = 0

        for puzzle in DotPuzzleCatalog.downloadedReferencePuzzles {
            let sheet = try XCTUnwrap(puzzle.sourceSheet, puzzle.id)
            let reference = try XCTUnwrap(puzzle.referenceArt, puzzle.id)
            let slot = reference.row * reference.columns + reference.column + 1
            let plan = try XCTUnwrap(
                DownloadedDotPuzzleColourArtwork.plan(sheet: sheet, slot: slot),
                "\(puzzle.id) needs an authored semantic colour plan"
            )
            planCount += 1

            XCTAssertTrue(
                (4...5).contains(plan.swatches.count),
                "\(puzzle.id) needs four or five meaningful colour groups"
            )
            XCTAssertEqual(
                plan.swatches.map(\.id),
                Array(1...plan.swatches.count),
                "\(puzzle.id) colour identifiers must be consecutive"
            )
            XCTAssertEqual(
                plan.swatches.filter(\.isBackground).count,
                1,
                "\(puzzle.id) needs exactly one semantic background"
            )
            XCTAssertTrue(
                plan.swatches.last?.isBackground == true,
                "\(puzzle.id) background must be hit-tested behind specific foreground regions"
            )

            let names = plan.swatches.map { $0.name.trimmingCharacters(in: .whitespacesAndNewlines) }
            XCTAssertEqual(
                Set(names.map { $0.lowercased() }).count,
                names.count,
                "\(puzzle.id) needs a distinct semantic name for every colour"
            )
            let signature = names.map { $0.lowercased() }.sorted().joined(separator: "|")
            XCTAssertTrue(
                semanticSignatures.insert(signature).inserted,
                "\(puzzle.id) reused another picture's semantic plan instead of describing this image"
            )

            for swatch in plan.swatches {
                swatchCount += 1
                let name = swatch.name.trimmingCharacters(in: .whitespacesAndNewlines)
                XCTAssertFalse(name.isEmpty, "\(puzzle.id) contains an unnamed colour group")
                XCTAssertNil(
                    name.range(
                        of: #"^(region|area|part|colou?r)\s*[0-9]*$"#,
                        options: [.regularExpression, .caseInsensitive]
                    ),
                    "\(puzzle.id) uses the generic name '\(name)' instead of describing the picture"
                )
                XCTAssertNotNil(
                    swatch.hex.range(of: #"^[0-9A-Fa-f]{6}$"#, options: .regularExpression),
                    "\(puzzle.id) \(name) has invalid RGB colour \(swatch.hex)"
                )

                let mask = swatch.maskArt
                XCTAssertEqual(mask.columns, 5, puzzle.id)
                XCTAssertEqual(mask.rows, 3, puzzle.id)
                XCTAssertEqual(mask.column, reference.column, "\(puzzle.id) mask is horizontally misaligned")
                XCTAssertEqual(mask.row, reference.row, "\(puzzle.id) mask is vertically misaligned")
                XCTAssertTrue((0..<mask.columns).contains(mask.column), puzzle.id)
                XCTAssertTrue((0..<mask.rows).contains(mask.row), puzzle.id)
                XCTAssertTrue(mask.assetName.hasPrefix("dot_colour_mask_"), mask.assetName)
                let maskTileName = DotSemanticMaskHitTester.tileAssetName(for: mask)
                let maskImage = try XCTUnwrap(
                    UIImage(named: maskTileName),
                    "Missing colour-mask tile \(maskTileName) for \(puzzle.id)"
                )
                let coverage = try sampledAlphaCoverage(of: maskImage)
                XCTAssertGreaterThan(coverage.visible, 0, "\(puzzle.id) \(name) has an empty mask")
                XCTAssertLessThan(
                    coverage.visible,
                    coverage.total,
                    "\(puzzle.id) \(name) mask incorrectly covers the entire tile"
                )

                let key = "\(mask.assetName):\(mask.column):\(mask.row)"
                XCTAssertTrue(
                    maskTiles.insert(key).inserted,
                    "Colour-mask tile \(key) is incorrectly shared by multiple semantic regions"
                )
                XCTAssertFalse(swatch.labelPoints.isEmpty, "\(puzzle.id) \(name) needs a touch/number anchor")
                for point in swatch.labelPoints {
                    XCTAssertTrue((0...1).contains(point.x), "\(puzzle.id) \(name) x=\(point.x)")
                    XCTAssertTrue((0...1).contains(point.y), "\(puzzle.id) \(name) y=\(point.y)")
                }
            }
        }

        XCTAssertEqual(planCount, 84)
        XCTAssertEqual(semanticSignatures.count, 84)
        XCTAssertEqual(maskTiles.count, swatchCount, "Every semantic group needs its own exact mask tile")
    }

    func testGiraffeUsesRealWorldSemanticColours() throws {
        let plan = try XCTUnwrap(DownloadedDotPuzzleColourArtwork.plan(sheet: "D1/D2", slot: 1))
        XCTAssertEqual(plan.swatches.count, 4)

        let background = try semanticSwatch(containing: "background", in: plan)
        let body = try semanticSwatch(containing: "body", in: plan)
        let spots = try semanticSwatch(containing: "spots", in: plan)
        let features = try semanticSwatch(containing: "features", in: plan)

        let skyRGB = try rgbComponents(background.hex)
        XCTAssertGreaterThan(skyRGB.blue, skyRGB.red, "The giraffe background should be blue")
        XCTAssertGreaterThan(skyRGB.blue, skyRGB.green, "The giraffe background should be blue")

        let bodyRGB = try rgbComponents(body.hex)
        XCTAssertGreaterThan(bodyRGB.red, bodyRGB.blue, "The giraffe body should be golden yellow")
        XCTAssertGreaterThan(bodyRGB.green, bodyRGB.blue, "The giraffe body should be golden yellow")

        let spotRGB = try rgbComponents(spots.hex)
        XCTAssertGreaterThan(spotRGB.red, spotRGB.green, "The giraffe spots should be warm brown")
        XCTAssertGreaterThan(spotRGB.green, spotRGB.blue, "The giraffe spots should be warm brown")

        let featureRGB = try rgbComponents(features.hex)
        XCTAssertGreaterThan(featureRGB.red, featureRGB.green, "The giraffe muzzle/inner ears should be pink")
        XCTAssertGreaterThan(featureRGB.red, featureRGB.blue, "The giraffe muzzle/inner ears should be pink")
    }

    func testSemanticColourProgressAwardsEachRegionOnlyOnce() throws {
        let puzzle = try XCTUnwrap(
            DotPuzzleCatalog.downloadedReferencePuzzles.first { $0.sourceSheet == "D1/D2" }
        )
        let plan = try XCTUnwrap(DownloadedDotPuzzleColourArtwork.plan(sheet: "D1/D2", slot: 1))
        let suiteName = "MaxPuzzlesTests.semanticColourProgress.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: suiteName)!
        defer { defaults.removePersistentDomain(forName: suiteName) }
        let storage = StorageService(defaults: defaults)
        let profile = UUID()
        storage.activateProfile(profile)

        let firstThree = Array(plan.swatches.prefix(3).map(\.id))
        for id in firstThree {
            storage.colorDotToDotRegion(id, for: puzzle.id)
            storage.colorDotToDotRegion(id, for: puzzle.id)
        }
        XCTAssertEqual(
            storage.coloredDotToDotRegions(for: puzzle.id),
            Set(firstThree),
            "Repeated taps or drag samples must not award duplicate marks"
        )
        XCTAssertNotEqual(
            storage.coloredDotToDotRegions(for: puzzle.id),
            Set(plan.swatches.map(\.id)),
            "Colouring is not complete while a semantic region remains untouched"
        )

        for id in plan.swatches.map(\.id) {
            storage.colorDotToDotRegion(id, for: puzzle.id)
        }
        XCTAssertEqual(
            storage.coloredDotToDotRegions(for: puzzle.id),
            Set(plan.swatches.map(\.id)),
            "Completion should mean every distinct semantic region has work"
        )

        storage.resetDotToDotColoring(for: puzzle.id)
        XCTAssertTrue(storage.coloredDotToDotRegions(for: puzzle.id).isEmpty)
    }

    func testTapAndPencilModesShareUniqueSemanticProgress() {
        XCTAssertEqual(DotColouringMode.allCases.map(\.rawValue), ["tapToFill", "shade"])

        var progress = DotColouringProgress(requiredRegionIDs: [1, 2, 3, 4])
        XCTAssertFalse(progress.isComplete)
        XCTAssertEqual(progress.completedCount, 0)

        XCTAssertTrue(progress.recordTap(in: 1))
        XCTAssertFalse(progress.recordTap(in: 1), "Repeated taps cannot award another mark")
        XCTAssertFalse(progress.recordTap(in: 99), "Unknown regions cannot award progress")
        XCTAssertEqual(progress.completedCount, 1)

        XCTAssertFalse(
            progress.recordStroke(
                in: 2,
                coverage: DotColourCoverageEvaluator.completionThreshold - 0.001
            ),
            "A tiny stroke must not complete an entire semantic region"
        )
        XCTAssertTrue(
            progress.recordStroke(in: 2, coverage: DotColourCoverageEvaluator.completionThreshold)
        )
        XCTAssertFalse(
            progress.recordStroke(in: 2, coverage: 1),
            "Many drag samples in one region count once"
        )
        XCTAssertFalse(
            progress.recordStroke(in: 1, coverage: 1),
            "Shading a region already tap-filled cannot award another mark"
        )
        XCTAssertEqual(progress.completedRegionIDs, [1, 2])
        XCTAssertFalse(progress.isComplete)

        XCTAssertTrue(progress.recordStroke(in: 3, coverage: 1))
        XCTAssertTrue(progress.recordTap(in: 4))
        XCTAssertEqual(progress.completedCount, progress.requiredCount)
        XCTAssertTrue(progress.isComplete, "Tap fills and genuine pencil strokes should combine")

        progress.reset()
        XCTAssertEqual(progress.completedCount, 0)
        XCTAssertFalse(progress.isComplete)
    }

    func testColouringOnlyAcceptsTheSelectedSemanticMask() {
        XCTAssertTrue(
            DotColouringInteractionPolicy.accepts(selectedSwatchID: 3, semanticRegionID: 3)
        )
        XCTAssertFalse(
            DotColouringInteractionPolicy.accepts(selectedSwatchID: 3, semanticRegionID: 2),
            "A selected brown-spots pot must not paint the yellow-body mask"
        )
        XCTAssertFalse(
            DotColouringInteractionPolicy.accepts(selectedSwatchID: 3, semanticRegionID: nil),
            "Touches outside all masks must not paint"
        )

        let inside = DotColouringInteractionPolicy.normalizedPoint(
            CGPoint(x: 80, y: 30),
            in: CGSize(width: 100, height: 60)
        )
        XCTAssertEqual(inside.x, 0.8, accuracy: 0.000_1)
        XCTAssertEqual(inside.y, 0.5, accuracy: 0.000_1)

        let clamped = DotColouringInteractionPolicy.normalizedPoint(
            CGPoint(x: -20, y: 90),
            in: CGSize(width: 100, height: 60)
        )
        XCTAssertEqual(clamped, CGPoint(x: 0, y: 1))

        let stroke = DotColourStroke(
            regionID: 3,
            swatchID: 3,
            points: [inside, clamped],
            normalizedLineWidth: 0.04
        )
        XCTAssertEqual(stroke.regionID, 3)
        XCTAssertEqual(stroke.swatchID, 3)
        XCTAssertEqual(stroke.points, [inside, clamped])
        XCTAssertEqual(stroke.normalizedLineWidth, 0.04, accuracy: 0.000_1)
    }

    func testPencilModeRequiresMeaningfulShadingBeforeAwardingProgress() {
        XCTAssertFalse(
            DotColouringInteractionPolicy.isMeaningfulStroke(
                inMaskSampleCount: 1,
                cumulativeInMaskDistance: 0
            ),
            "A tap in pencil mode is not shading"
        )
        XCTAssertFalse(
            DotColouringInteractionPolicy.isMeaningfulStroke(
                inMaskSampleCount: 2,
                cumulativeInMaskDistance: 0.20
            ),
            "A gesture needs enough actual in-mask samples"
        )
        XCTAssertFalse(
            DotColouringInteractionPolicy.isMeaningfulStroke(
                inMaskSampleCount: 3,
                cumulativeInMaskDistance: 0.011
            ),
            "Tiny accidental movement must not be stored as shading"
        )
        XCTAssertTrue(
            DotColouringInteractionPolicy.isMeaningfulStroke(
                inMaskSampleCount: 3,
                cumulativeInMaskDistance: 0.012
            )
        )
    }

    func testPencilCoverageAndPersistenceAreBounded() async throws {
        let plan = try XCTUnwrap(DownloadedDotPuzzleColourArtwork.plan(sheet: "D1/D2", slot: 1))
        let swatch = try XCTUnwrap(plan.swatches.first)
        let tileAssetName = DotSemanticMaskHitTester.tileAssetName(for: swatch.maskArt)
        let shippedTile = try XCTUnwrap(UIImage(named: tileAssetName)?.cgImage)
        let cropped = try XCTUnwrap(DotSemanticMaskHitTester.croppedImage(for: swatch.maskArt)?.cgImage)
        XCTAssertNotEqual(tileAssetName, swatch.maskArt.assetName)
        XCTAssertEqual(shippedTile.width, 512)
        XCTAssertEqual(shippedTile.height, 512)
        XCTAssertEqual(cropped.width, shippedTile.width)
        XCTAssertEqual(cropped.height, shippedTile.height)
        XCTAssertLessThanOrEqual(DotSemanticMaskHitTester.maximumCacheCostBytes, 24 * 1_024 * 1_024)
        XCTAssertTrue(DotSemanticMaskHitTester.hasCachedImage(for: swatch.maskArt))
        DotSemanticMaskHitTester.release(plan, referenceArt: nil)
        XCTAssertFalse(DotSemanticMaskHitTester.hasCachedImage(for: swatch.maskArt))

        let anchor = try XCTUnwrap(swatch.labelPoints.first)
        let tinyStroke = DotColourStroke(
            regionID: swatch.id,
            swatchID: swatch.id,
            points: [anchor, CGPoint(x: anchor.x + 0.015, y: anchor.y)]
        )
        XCTAssertLessThan(
            DotColourCoverageEvaluator.coverage(of: [tinyStroke], in: swatch.maskArt),
            DotColourCoverageEvaluator.completionThreshold,
            "One small mark must not fill the whole colour group"
        )

        var sampled = DotColourStroke(regionID: 1, swatchID: 1, points: [.zero])
        for index in 1...2_000 {
            let point = CGPoint(
                x: CGFloat(index % 101) / 100,
                y: CGFloat((index * 7) % 101) / 100
            )
            _ = DotColourStrokeSampler.append(point, to: &sampled)
        }
        XCTAssertLessThanOrEqual(sampled.points.count, DotColourStrokeSampler.maximumPointsPerStroke)

        let suiteName = "MaxPuzzlesTests.dotColourSnapshot.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        let storageDirectory = temporaryTestDirectory(named: "dot-colouring-snapshots")
        defer {
            defaults.removePersistentDomain(forName: suiteName)
            try? FileManager.default.removeItem(at: storageDirectory)
        }
        let store = DotColouringSnapshotStore(
            defaults: defaults,
            storageDirectory: storageDirectory
        )
        let profile = UUID()
        let snapshot = DotColouringSnapshot(tapFilledRegionIDs: [2], strokes: [tinyStroke, sampled])
        let session = await store.beginSession(puzzleID: "picture", profileID: profile)
        let savedInitialSnapshot = await store.save(
            snapshot,
            puzzleID: "picture",
            profileID: profile,
            sessionToken: session.token,
            revision: 1
        )
        XCTAssertTrue(savedInitialSnapshot)
        let reloaded = await DotColouringSnapshotStore(
            defaults: defaults,
            storageDirectory: storageDirectory
        )
            .beginSession(puzzleID: "picture", profileID: profile)
        assertColouringSnapshot(reloaded.snapshot, equals: snapshot)
        let v2Key = "maxpuzzles.profile.\(profile.uuidString).dotToDot.colouringSnapshot.v2.picture"
        XCTAssertNil(defaults.data(forKey: v2Key), "Large v3 snapshots belong in Application Support")
        XCTAssertFalse(
            try FileManager.default.contentsOfDirectory(
                at: storageDirectory,
                includingPropertiesForKeys: nil
            ).isEmpty,
            "A successful save must create an atomic v3 snapshot file"
        )
        let otherProfile = await store.beginSession(puzzleID: "picture", profileID: UUID())
        XCTAssertEqual(otherProfile.snapshot, .empty)

        let backgroundSnapshot = DotColouringSnapshot(
            tapFilledRegionIDs: [2, 3],
            strokes: [tinyStroke]
        )
        let savedBackgroundSnapshot = await store.save(
            backgroundSnapshot,
            puzzleID: "picture",
            profileID: profile,
            sessionToken: reloaded.token,
            revision: 1
        )
        XCTAssertTrue(savedBackgroundSnapshot)
        let resetSnapshot = await store.reset(
            puzzleID: "picture",
            profileID: profile,
            sessionToken: reloaded.token,
            revision: 2
        )
        XCTAssertTrue(resetSnapshot)
        let acceptedStaleSnapshot = await store.save(
            backgroundSnapshot,
            puzzleID: "picture",
            profileID: profile,
            sessionToken: reloaded.token,
            revision: 1
        )
        XCTAssertFalse(acceptedStaleSnapshot, "A delayed pre-reset save must not restore erased colouring")
        let afterReset = await store.beginSession(puzzleID: "picture", profileID: profile)
        XCTAssertEqual(afterReset.snapshot, .empty)

        let legacyProfile = UUID()
        let legacyKey = "maxpuzzles.profile.\(legacyProfile.uuidString).dotToDot.colouringSnapshot.v1.picture"
        defaults.set(try JSONEncoder().encode(snapshot), forKey: legacyKey)
        let migrated = await store.beginSession(puzzleID: "picture", profileID: legacyProfile)
        assertColouringSnapshot(migrated.snapshot, equals: snapshot)
        XCTAssertNil(defaults.data(forKey: legacyKey))

        let corruptProfile = UUID()
        let corruptKey = "maxpuzzles.profile.\(corruptProfile.uuidString).dotToDot.colouringSnapshot.v2.picture"
        defaults.set(Data("not-json".utf8), forKey: corruptKey)
        let recovered = await store.beginSession(puzzleID: "picture", profileID: corruptProfile)
        XCTAssertTrue(recovered.recoveredFromCorruptData)
        XCTAssertEqual(recovered.snapshot, .empty)
        XCTAssertNil(defaults.data(forKey: corruptKey))
    }

    func testEveryColouringMaskAndReferenceUsesAShippedPrecroppedTile() throws {
        var uniqueArtwork: [String: DotPuzzleReferenceArt] = [:]

        for puzzle in DotPuzzleCatalog.downloadedReferencePuzzles {
            let reference = try XCTUnwrap(puzzle.referenceArt, puzzle.id)
            let referenceName = DotSemanticMaskHitTester.tileAssetName(for: reference)
            uniqueArtwork[referenceName] = reference

            let sheet = try XCTUnwrap(puzzle.sourceSheet, puzzle.id)
            let slot = reference.row * reference.columns + reference.column + 1
            let plan = try XCTUnwrap(
                DownloadedDotPuzzleColourArtwork.plan(sheet: sheet, slot: slot),
                puzzle.id
            )
            for swatch in plan.swatches {
                let name = DotSemanticMaskHitTester.tileAssetName(for: swatch.maskArt)
                uniqueArtwork[name] = swatch.maskArt
            }
        }

        XCTAssertEqual(uniqueArtwork.count, 490, "The direct-tile inventory must cover all shipped art")
        let retiredAtlasNames = Set(uniqueArtwork.values.map(\.assetName))
        for atlasName in retiredAtlasNames {
            XCTAssertNil(
                UIImage(named: atlasName),
                "Unused full atlas \(atlasName) must not remain in the shipping asset catalog"
            )
        }
        for (assetName, art) in uniqueArtwork {
            let image = try XCTUnwrap(UIImage(named: assetName), "Missing direct tile \(assetName)")
            let source = try XCTUnwrap(image.cgImage, assetName)
            XCTAssertEqual(source.width, 512, assetName)
            XCTAssertEqual(source.height, 512, assetName)
            XCTAssertNotEqual(assetName, art.assetName, "Production must not fall back to an atlas")
        }

        let giraffePlan = try XCTUnwrap(
            DownloadedDotPuzzleColourArtwork.plan(sheet: "D1/D2", slot: 1)
        )
        for swatch in giraffePlan.swatches {
            try assertRuntimeTileMatchesShippedAsset(swatch.maskArt)
        }
        let lastReference = try XCTUnwrap(
            DotPuzzleCatalog.downloadedReferencePuzzles.last?.referenceArt
        )
        try assertRuntimeTileMatchesShippedAsset(lastReference)
    }

    func testIncrementalPencilCoverageMatchesFreshEvaluationThroughHistoryEviction() throws {
        let plan = try XCTUnwrap(DownloadedDotPuzzleColourArtwork.plan(sheet: "D1/D2", slot: 1))
        let swatch = try XCTUnwrap(plan.swatches.first)
        var accumulator = try XCTUnwrap(
            DotColourCoverageEvaluator.makeAccumulator(in: swatch.maskArt)
        )
        var retainedStrokes: [DotColourStroke] = []

        for index in 0..<(DotColourStrokeSampler.maximumStrokesPerRegion + 8) {
            let y = CGFloat((index * 7) % 29 + 1) / 30
            let stroke = DotColourStroke(
                regionID: swatch.id,
                swatchID: swatch.id,
                points: [
                    CGPoint(x: 0.03, y: y),
                    CGPoint(x: 0.28, y: y),
                    CGPoint(x: 0.54, y: min(y + 0.018, 0.98))
                ]
            )
            retainedStrokes.append(stroke)
            retainedStrokes = DotColourStrokeSampler.bounded(retainedStrokes)

            let incremental = accumulator.replaceStrokes(retainedStrokes)
            let fresh = DotColourCoverageEvaluator.coverage(
                of: retainedStrokes,
                in: swatch.maskArt
            )
            XCTAssertEqual(incremental, fresh, accuracy: 0.000_000_001, "stroke \(index)")
            XCTAssertEqual(
                accumulator.replaceStrokes(retainedStrokes),
                incremental,
                accuracy: 0.000_000_001,
                "An unchanged vector history must return cached coverage"
            )
        }
        XCTAssertEqual(
            retainedStrokes.count,
            DotColourStrokeSampler.maximumStrokesPerRegion,
            "The test must exercise the accumulator's eviction/rebuild path"
        )
    }

    func testColouringSnapshotMigratesV2ToFileAndRetainsLegacyDataWhenFileWriteFails() async throws {
        struct LegacyV2Envelope: Codable {
            let token: UUID
            let revision: Int
            let snapshot: DotColouringSnapshot
        }

        let suiteName = "MaxPuzzlesTests.dotColourV2Migration.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        let storageDirectory = temporaryTestDirectory(named: "dot-colouring-v2-migration")
        defer {
            defaults.removePersistentDomain(forName: suiteName)
            try? FileManager.default.removeItem(at: storageDirectory)
        }

        let profile = UUID()
        let v2Key = "maxpuzzles.profile.\(profile.uuidString).dotToDot.colouringSnapshot.v2.picture"
        let snapshot = DotColouringSnapshot(
            tapFilledRegionIDs: [1, 3],
            strokes: [
                DotColourStroke(
                    regionID: 2,
                    swatchID: 2,
                    points: [CGPoint(x: 0.2, y: 0.3), CGPoint(x: 0.6, y: 0.7)]
                )
            ]
        )
        defaults.set(
            try JSONEncoder().encode(
                LegacyV2Envelope(token: UUID(), revision: 7, snapshot: snapshot)
            ),
            forKey: v2Key
        )

        let store = DotColouringSnapshotStore(
            defaults: defaults,
            storageDirectory: storageDirectory
        )
        let migrated = await store.beginSession(puzzleID: "picture", profileID: profile)
        assertColouringSnapshot(migrated.snapshot, equals: snapshot)
        XCTAssertNil(defaults.data(forKey: v2Key))
        XCTAssertEqual(
            try FileManager.default.contentsOfDirectory(
                at: storageDirectory,
                includingPropertiesForKeys: nil
            ).filter { $0.pathExtension == "json" }.count,
            1
        )

        let reopened = await DotColouringSnapshotStore(
            defaults: defaults,
            storageDirectory: storageDirectory
        ).beginSession(puzzleID: "picture", profileID: profile)
        assertColouringSnapshot(reopened.snapshot, equals: snapshot)

        let v3File = try XCTUnwrap(
            FileManager.default.contentsOfDirectory(
                at: storageDirectory,
                includingPropertiesForKeys: nil
            ).first { $0.pathExtension == "json" }
        )
        try Data("corrupt-v3".utf8).write(to: v3File, options: .atomic)
        let recoveredV3 = await DotColouringSnapshotStore(
            defaults: defaults,
            storageDirectory: storageDirectory
        ).beginSession(puzzleID: "picture", profileID: profile)
        XCTAssertTrue(recoveredV3.recoveredFromCorruptData)
        XCTAssertEqual(recoveredV3.snapshot, .empty)

        let blockedProfile = UUID()
        let blockedLegacyKey = "maxpuzzles.profile.\(blockedProfile.uuidString).dotToDot.colouringSnapshot.v1.picture"
        defaults.set(try JSONEncoder().encode(snapshot), forKey: blockedLegacyKey)
        let blockedPath = temporaryTestDirectory(named: "dot-colouring-blocked-file")
        try FileManager.default.createDirectory(
            at: blockedPath.deletingLastPathComponent(),
            withIntermediateDirectories: true
        )
        try Data("not-a-directory".utf8).write(to: blockedPath, options: .atomic)
        defer { try? FileManager.default.removeItem(at: blockedPath) }

        let blockedStore = DotColouringSnapshotStore(
            defaults: defaults,
            storageDirectory: blockedPath
        )
        let unsavedMigration = await blockedStore.beginSession(
            puzzleID: "picture",
            profileID: blockedProfile
        )
        assertColouringSnapshot(unsavedMigration.snapshot, equals: snapshot)
        XCTAssertNotNil(
            defaults.data(forKey: blockedLegacyKey),
            "Legacy data may be removed only after its atomic v3 file succeeds"
        )
    }

    func testDotToDotConnectionProgressPersistsByProfilePuzzleAndPlayStyle() async throws {
        let suiteName = "MaxPuzzlesTests.dotConnectionProgress.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        defer { defaults.removePersistentDomain(forName: suiteName) }
        let profile = UUID()
        let otherProfile = UUID()
        let store = DotToDotProgressStore(defaults: defaults)

        let tapSession = await store.beginSession(
            puzzleID: "rocket",
            profileID: profile,
            interactionMode: .tap,
            pointCount: 20
        )
        let savedTapProgress = await store.save(
            currentIndex: 7,
            puzzleID: "rocket",
            profileID: profile,
            interactionMode: .tap,
            pointCount: 20,
            sessionToken: tapSession.token
        )
        XCTAssertTrue(savedTapProgress)
        let acceptedOlderProgress = await store.save(
            currentIndex: 3,
            puzzleID: "rocket",
            profileID: profile,
            interactionMode: .tap,
            pointCount: 20,
            sessionToken: tapSession.token
        )
        XCTAssertTrue(acceptedOlderProgress)

        // A new actor represents a genuine relaunch rather than an in-memory cache hit.
        let relaunchedStore = DotToDotProgressStore(defaults: defaults)
        let restoredTap = await relaunchedStore.beginSession(
            puzzleID: "rocket",
            profileID: profile,
            interactionMode: .tap,
            pointCount: 20
        )
        XCTAssertEqual(restoredTap.currentIndex, 7)

        let trace = await relaunchedStore.beginSession(
            puzzleID: "rocket",
            profileID: profile,
            interactionMode: .trace,
            pointCount: 20
        )
        XCTAssertEqual(trace.currentIndex, 0)
        let differentPuzzle = await relaunchedStore.beginSession(
            puzzleID: "moon",
            profileID: profile,
            interactionMode: .tap,
            pointCount: 20
        )
        XCTAssertEqual(differentPuzzle.currentIndex, 0)
        let differentChild = await relaunchedStore.beginSession(
            puzzleID: "rocket",
            profileID: otherProfile,
            interactionMode: .tap,
            pointCount: 20
        )
        XCTAssertEqual(differentChild.currentIndex, 0)
    }

    func testDotToDotConnectionCompletionAndRestartCannotBeUndoneByLateWrites() async throws {
        let suiteName = "MaxPuzzlesTests.dotConnectionReset.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        defer { defaults.removePersistentDomain(forName: suiteName) }
        let profile = UUID()
        let store = DotToDotProgressStore(defaults: defaults)

        let session = await store.beginSession(
            puzzleID: "fish",
            profileID: profile,
            interactionMode: .trace,
            pointCount: 10
        )
        let savedInitialProgress = await store.save(
            currentIndex: 6,
            puzzleID: "fish",
            profileID: profile,
            interactionMode: .trace,
            pointCount: 10,
            sessionToken: session.token
        )
        XCTAssertTrue(savedInitialProgress)
        let clearedProgress = await store.clear(
            puzzleID: "fish",
            profileID: profile,
            interactionMode: .trace,
            sessionToken: session.token
        )
        XCTAssertTrue(clearedProgress)
        let acceptedLateCompletionWrite = await store.save(
            currentIndex: 7,
            puzzleID: "fish",
            profileID: profile,
            interactionMode: .trace,
            pointCount: 10,
            sessionToken: session.token
        )
        XCTAssertFalse(acceptedLateCompletionWrite, "A save already in flight must not revive completed progress")

        let afterCompletion = await store.beginSession(
            puzzleID: "fish",
            profileID: profile,
            interactionMode: .trace,
            pointCount: 10
        )
        XCTAssertEqual(afterCompletion.currentIndex, 0)
        let restartedSession = await store.restart(
            puzzleID: "fish",
            profileID: profile,
            interactionMode: .trace,
            sessionToken: afterCompletion.token
        )
        let restarted = try XCTUnwrap(restartedSession)
        let acceptedPreRestartWrite = await store.save(
            currentIndex: 3,
            puzzleID: "fish",
            profileID: profile,
            interactionMode: .trace,
            pointCount: 10,
            sessionToken: afterCompletion.token
        )
        XCTAssertFalse(acceptedPreRestartWrite, "Restart must invalidate writes from the previous attempt")
        let savedRestartedProgress = await store.save(
            currentIndex: 1,
            puzzleID: "fish",
            profileID: profile,
            interactionMode: .trace,
            pointCount: 10,
            sessionToken: restarted.token
        )
        XCTAssertTrue(savedRestartedProgress)
    }

    func testDotToDotConnectionQueueDrainsFinalProgressBeforeReopenRotatesToken() async throws {
        let suiteName = "MaxPuzzlesTests.dotConnectionCloseRace.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        defer { defaults.removePersistentDomain(forName: suiteName) }
        let profile = UUID()
        let store = DotToDotProgressStore(defaults: defaults)
        let queue = DotToDotPersistenceQueue()
        let resource = DotToDotPersistenceQueue.Resource.connection(
            puzzleID: "race-rocket",
            profileID: profile,
            interactionMode: .tap
        )
        let session = await store.beginSession(
            puzzleID: "race-rocket",
            profileID: profile,
            interactionMode: .tap,
            pointCount: 20
        )

        queue.enqueue(for: resource) {
            // Model a save that was still suspended when the child pressed Close.
            try? await Task.sleep(nanoseconds: 25_000_000)
            _ = await store.save(
                currentIndex: 4,
                puzzleID: "race-rocket",
                profileID: profile,
                interactionMode: .tap,
                pointCount: 20,
                sessionToken: session.token
            )
        }
        queue.enqueue(for: resource) {
            _ = await store.save(
                currentIndex: 5,
                puzzleID: "race-rocket",
                profileID: profile,
                interactionMode: .tap,
                pointCount: 20,
                sessionToken: session.token
            )
        }

        // This is the production reopen order: drain all writes registered by the old view, then
        // begin a session (which is allowed to replace the token only after the final save lands).
        await queue.drain(resource)
        let reopened = await store.beginSession(
            puzzleID: "race-rocket",
            profileID: profile,
            interactionMode: .tap,
            pointCount: 20
        )
        XCTAssertEqual(reopened.currentIndex, 5)
    }

    func testDotToDotColouringQueueDrainsFinalEditBeforeReopenRotatesToken() async throws {
        let suiteName = "MaxPuzzlesTests.dotColourCloseRace.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        let storageDirectory = temporaryTestDirectory(named: "dot-colouring-close-race")
        defer {
            defaults.removePersistentDomain(forName: suiteName)
            try? FileManager.default.removeItem(at: storageDirectory)
        }
        let profile = UUID()
        let store = DotColouringSnapshotStore(
            defaults: defaults,
            storageDirectory: storageDirectory
        )
        let queue = DotToDotPersistenceQueue()
        let resource = DotToDotPersistenceQueue.Resource.colouring(
            puzzleID: "race-picture",
            profileID: profile
        )
        let session = await store.beginSession(puzzleID: "race-picture", profileID: profile)
        let first = DotColouringSnapshot(tapFilledRegionIDs: [1], strokes: [])
        let final = DotColouringSnapshot(tapFilledRegionIDs: [1, 2], strokes: [])

        queue.enqueue(for: resource) {
            try? await Task.sleep(nanoseconds: 25_000_000)
            _ = await store.save(
                first,
                puzzleID: "race-picture",
                profileID: profile,
                sessionToken: session.token,
                revision: 1
            )
        }
        queue.enqueue(for: resource) {
            _ = await store.save(
                final,
                puzzleID: "race-picture",
                profileID: profile,
                sessionToken: session.token,
                revision: 2
            )
        }

        await queue.drain(resource)
        let reopened = await store.beginSession(puzzleID: "race-picture", profileID: profile)
        XCTAssertEqual(reopened.snapshot, final)
    }

    func testDotToDotColouringAnnouncementPolicyDoesNotReplaceFastOpeningInstruction() {
        XCTAssertEqual(
            DotColouringAccessibilityAnnouncementPolicy.opening(for: .tapToFill),
            "Colouring opened. Choose a colour pot, then tap a space with the same number."
        )
        XCTAssertNil(
            DotColouringAccessibilityAnnouncementPolicy.ready(
                afterPrewarm: DotColouringAccessibilityAnnouncementPolicy.minimumReadyStatusDelay - 0.01,
                mode: .tapToFill
            )
        )
        XCTAssertEqual(
            DotColouringAccessibilityAnnouncementPolicy.ready(
                afterPrewarm: DotColouringAccessibilityAnnouncementPolicy.minimumReadyStatusDelay,
                mode: .tapToFill
            ),
            "Colours ready. Choose a colour pot, then tap a space with the same number."
        )
    }

    func testFreshDotToDotLoadChangesAutomaticHintTaskIdentityAtIndexZero() {
        let beforeLoad = DotToDotAutomaticHintTaskID(
            hasLoadedConnectionProgress: false,
            currentIndex: 0
        )
        let freshPuzzleAfterLoad = DotToDotAutomaticHintTaskID(
            hasLoadedConnectionProgress: true,
            currentIndex: 0
        )
        let afterFirstDot = DotToDotAutomaticHintTaskID(
            hasLoadedConnectionProgress: true,
            currentIndex: 1
        )

        XCTAssertNotEqual(
            beforeLoad,
            freshPuzzleAfterLoad,
            "Loading a fresh puzzle must restart the automatic hint task for number 1"
        )
        XCTAssertNotEqual(freshPuzzleAfterLoad, afterFirstDot)
    }

    func testDotToDotConnectionStoreRecoversFromCorruptData() async throws {
        let suiteName = "MaxPuzzlesTests.dotConnectionCorrupt.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        defer { defaults.removePersistentDomain(forName: suiteName) }
        let profile = UUID()
        let key = "maxpuzzles.profile.\(profile.uuidString).dotToDot.connectionProgress.v1.tap.star"
        defaults.set(Data("not-json".utf8), forKey: key)

        let store = DotToDotProgressStore(defaults: defaults)
        let recovered = await store.beginSession(
            puzzleID: "star",
            profileID: profile,
            interactionMode: .tap,
            pointCount: 12
        )
        XCTAssertTrue(recovered.recoveredFromCorruptData)
        XCTAssertEqual(recovered.currentIndex, 0)
        let savedAfterRecovery = await store.save(
            currentIndex: 1,
            puzzleID: "star",
            profileID: profile,
            interactionMode: .tap,
            pointCount: 12,
            sessionToken: recovered.token
        )
        XCTAssertTrue(savedAfterRecovery, "A recovered store must remain writable")
        XCTAssertFalse(DotToDotRestartPolicy.requiresConfirmation(currentIndex: 0))
        XCTAssertTrue(DotToDotRestartPolicy.requiresConfirmation(currentIndex: 1))
    }

    func testDotToDotChildFacingAndSpokenCopyUsesEverydayNumberLanguage() throws {
        let prohibitedTerm = ["numer", "al"].joined()
        let representativeCopy = DotInteractionMode.allCases.flatMap {
            [$0.title, $0.shortInstruction]
        } + DotToDotTier.allCases.flatMap {
            [$0.title, $0.subtitle, $0.rangeLabel]
        } + [
            NumeralSpeechService.promptText(for: 7),
            NumeralSpeechService.numberText(for: 7),
            NumeralSpeechService.celebrationText(for: "rocket"),
            NumeralSpeechService.completionText(finalNumber: 20, picture: "rocket"),
            NumeralSpeechService.starCountText(for: 4)
        ]

        for copy in representativeCopy {
            XCTAssertFalse(
                copy.localizedCaseInsensitiveContains(prohibitedTerm),
                "Child-facing copy must use everyday number language: \(copy)"
            )
        }
        XCTAssertEqual(NumeralSpeechService.promptText(for: 7), "Find number 7.")

        // Keep inline menu, game, completion, hint and accessibility strings covered too. Remove
        // interpolation expressions before checking so internal variable/type names can stay precise.
        let testsFile = URL(fileURLWithPath: #filePath)
        let iosAppRoot = testsFile
            .deletingLastPathComponent()
            .deletingLastPathComponent()
        let dotModule = iosAppRoot.appendingPathComponent("MaxPuzzles/Modules/DotToDot")
        let hubSources = [
            iosAppRoot.appendingPathComponent("MaxPuzzles/Hub/Views/MainHubView.swift"),
            iosAppRoot.appendingPathComponent("MaxPuzzles/Hub/Views/SettingsView.swift")
        ]
        let dotSources = try FileManager.default
            .contentsOfDirectory(at: dotModule, includingPropertiesForKeys: nil)
            .filter { $0.pathExtension == "swift" }
        let quotedStringPattern = try NSRegularExpression(pattern: #""(?:\\.|[^"\\])*""#)
        let interpolationPattern = try NSRegularExpression(pattern: #"\\\([^)]*\)"#)

        for sourceURL in dotSources + hubSources {
            let source = try String(contentsOf: sourceURL, encoding: .utf8)
            let sourceRange = NSRange(source.startIndex..., in: source)
            for match in quotedStringPattern.matches(in: source, range: sourceRange) {
                guard let matchRange = Range(match.range, in: source) else { continue }
                let literal = String(source[matchRange])
                let literalRange = NSRange(literal.startIndex..., in: literal)
                let childFacingText = interpolationPattern.stringByReplacingMatches(
                    in: literal,
                    range: literalRange,
                    withTemplate: ""
                )
                XCTAssertFalse(
                    childFacingText.localizedCaseInsensitiveContains(prohibitedTerm),
                    "\(sourceURL.lastPathComponent) contains child-facing technical copy: \(literal)"
                )
            }
        }
    }

    func testDotToDotCompletionSpeechKeepsFinalNumberBeforeCelebration() {
        let finalNumber = NumeralSpeechService.numberText(for: 20)
        let celebration = NumeralSpeechService.celebrationText(for: "rocket")

        XCTAssertEqual(
            NumeralSpeechService.completionText(finalNumber: 20, picture: "rocket"),
            "\(finalNumber). \(celebration)"
        )
        XCTAssertEqual(
            NumeralSpeechService.completionText(finalNumber: 20, picture: "rocket"),
            "20. Well done! You found the rocket."
        )
    }

    func testSubitizingBonusUsesDistinctChoicesAndStandardOneToFivePatterns() {
        for quantity in 1...5 {
            let choices = SubitizingChallenge.choices(for: quantity, puzzleID: "picture-\(quantity)")
            XCTAssertEqual(choices.count, 3)
            XCTAssertEqual(Set(choices).count, 3)
            XCTAssertTrue(choices.contains(quantity))
            XCTAssertEqual(SubitizingChallenge.pattern(for: quantity).count, quantity)
        }
    }

    func testDotToDotProgressAndPlayStyleStaySeparatePerProfile() {
        let suiteName = "MaxPuzzlesTests.dotProfiles.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: suiteName)!
        defer { defaults.removePersistentDomain(forName: suiteName) }
        let storage = StorageService(defaults: defaults)
        let mia = UUID()
        let leo = UUID()
        let miaPuzzle = DotPuzzleCatalog.all[0]
        let leoPuzzle = DotPuzzleCatalog.all[1]

        storage.activateProfile(mia)
        XCTAssertTrue(storage.markDotToDotPuzzleCompleted(miaPuzzle.id))
        XCTAssertFalse(storage.markDotToDotPuzzleCompleted(miaPuzzle.id), "A replay is not a new milestone")
        storage.setDotToDotInteractionMode(.trace)
        storage.colorDotToDotRegion(1, for: miaPuzzle.id)
        storage.colorDotToDotRegion(2, for: miaPuzzle.id)

        storage.activateProfile(leo)
        XCTAssertTrue(storage.dotToDotCompletedPuzzles.isEmpty)
        XCTAssertEqual(storage.dotToDotInteractionMode, .tap)
        XCTAssertTrue(storage.coloredDotToDotRegions(for: miaPuzzle.id).isEmpty)
        XCTAssertTrue(storage.markDotToDotPuzzleCompleted(leoPuzzle.id))
        storage.colorDotToDotRegion(1, for: leoPuzzle.id)

        storage.activateProfile(mia)
        XCTAssertEqual(storage.dotToDotCompletedPuzzles, [miaPuzzle.id])
        XCTAssertEqual(storage.dotToDotInteractionMode, .trace)
        XCTAssertEqual(storage.coloredDotToDotRegions(for: miaPuzzle.id), [1, 2])
        XCTAssertTrue(storage.coloredDotToDotRegions(for: leoPuzzle.id).isEmpty)
    }

    func testCloudMergeKeepsTheStrongestProgressFromBothDevices() {
        let profileID = UUID()
        let older = CometChildProfile(
            id: profileID,
            name: "Mia",
            writingHand: .right,
            createdAt: Date(timeIntervalSince1970: 100)
        )
        var renamed = older
        renamed.name = "Mia Rose"

        var localProgress = CloudProfileProgress()
        localProgress.dotToDotCompletedPuzzles = ["rocket", "star"]
        localProgress.dotToDotColoredRegions = ["rocket": [1, 2]]
        localProgress.cometWriterCompletedLetters = ["a"]
        localProgress.cometWriterBestScores = ["a": 82]
        localProgress.storyLevels["1-1"] = CloudLevelProgress(
            completed: true, stars: 2, bestTimeSeconds: 42, attempts: 3
        )

        var remoteProgress = CloudProfileProgress()
        remoteProgress.dotToDotCompletedPuzzles = ["star", "fish"]
        remoteProgress.dotToDotColoredRegions = ["rocket": [2, 3], "fish": [1]]
        remoteProgress.cometWriterCompletedLetters = ["b"]
        remoteProgress.cometWriterBestScores = ["a": 94, "b": 76]
        remoteProgress.storyLevels["1-1"] = CloudLevelProgress(
            completed: true, stars: 3, bestTimeSeconds: 38, attempts: 2
        )

        let local = CloudProgressEnvelope(
            profiles: [older],
            profileModifiedAt: [profileID.uuidString: Date(timeIntervalSince1970: 200)],
            deletedProfileAt: [:],
            progressByProfile: [profileID.uuidString: localProgress]
        )
        let remote = CloudProgressEnvelope(
            profiles: [renamed],
            profileModifiedAt: [profileID.uuidString: Date(timeIntervalSince1970: 300)],
            deletedProfileAt: [:],
            progressByProfile: [profileID.uuidString: remoteProgress]
        )

        let merged = CloudProgressMerger.merge(local: local, remote: remote)
        XCTAssertEqual(merged.profiles.first?.name, "Mia Rose")
        let progress = try! XCTUnwrap(merged.progressByProfile[profileID.uuidString])
        XCTAssertEqual(Set(progress.dotToDotCompletedPuzzles), ["rocket", "star", "fish"])
        XCTAssertEqual(progress.dotToDotColoredRegions?["rocket"], [1, 2, 3])
        XCTAssertEqual(progress.dotToDotColoredRegions?["fish"], [1])
        XCTAssertEqual(Set(progress.cometWriterCompletedLetters), ["a", "b"])
        XCTAssertEqual(progress.cometWriterBestScores["a"], 94)
        XCTAssertEqual(progress.storyLevels["1-1"]?.stars, 3)
        XCTAssertEqual(progress.storyLevels["1-1"]?.bestTimeSeconds, 38)
        XCTAssertEqual(progress.storyLevels["1-1"]?.attempts, 3)
    }

    func testCloudProfileDeletionWinsOnlyWhenItIsNewerThanTheProfile() {
        let profile = CometChildProfile(
            id: UUID(),
            name: "Leo",
            createdAt: Date(timeIntervalSince1970: 100)
        )
        let id = profile.id.uuidString
        let local = CloudProgressEnvelope(
            profiles: [profile],
            profileModifiedAt: [id: Date(timeIntervalSince1970: 200)],
            deletedProfileAt: [:],
            progressByProfile: [id: CloudProfileProgress()]
        )
        let remote = CloudProgressEnvelope(
            profiles: [],
            profileModifiedAt: [:],
            deletedProfileAt: [id: Date(timeIntervalSince1970: 300)],
            progressByProfile: [:]
        )

        // The merger's last-profile guard keeps one usable child even under a concurrent delete.
        let merged = CloudProgressMerger.merge(local: local, remote: remote)
        XCTAssertEqual(merged.profiles.count, 1)
        XCTAssertNil(merged.deletedProfileAt[id])
    }

    func testNewerCloudResetCannotBeUndoneByStaleDeviceProgress() {
        let oldProfile = CometChildProfile(
            id: UUID(),
            name: "Old progress",
            createdAt: Date(timeIntervalSince1970: 100)
        )
        let freshProfile = CometChildProfile(
            id: UUID(),
            name: "Fresh start",
            createdAt: Date(timeIntervalSince1970: 400)
        )
        var oldProgress = CloudProfileProgress()
        oldProgress.dotToDotCompletedPuzzles = ["rocket"]
        let stale = CloudProgressEnvelope(
            resetAt: nil,
            profiles: [oldProfile],
            profileModifiedAt: [oldProfile.id.uuidString: Date(timeIntervalSince1970: 300)],
            deletedProfileAt: [:],
            progressByProfile: [oldProfile.id.uuidString: oldProgress]
        )
        let reset = CloudProgressEnvelope(
            resetAt: Date(timeIntervalSince1970: 500),
            profiles: [freshProfile],
            profileModifiedAt: [freshProfile.id.uuidString: Date(timeIntervalSince1970: 500)],
            deletedProfileAt: [:],
            progressByProfile: [freshProfile.id.uuidString: CloudProfileProgress()]
        )

        let resetWinsAsRemote = CloudProgressMerger.merge(local: stale, remote: reset)
        let resetWinsAsLocal = CloudProgressMerger.merge(local: reset, remote: stale)
        XCTAssertEqual(resetWinsAsRemote.profiles.map(\.id), [freshProfile.id])
        XCTAssertEqual(resetWinsAsLocal.profiles.map(\.id), [freshProfile.id])
        XCTAssertTrue(
            resetWinsAsRemote.progressByProfile[freshProfile.id.uuidString]?
                .dotToDotCompletedPuzzles.isEmpty == true
        )
    }

    func testParentPlayTimerRequiresPasscodeAndLocksAcrossRelaunch() throws {
        let suiteName = "ParentPlayTimerTests.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        defer { defaults.removePersistentDomain(forName: suiteName) }

        var now = Date(timeIntervalSince1970: 1_800_000_000)
        let passcodeStore = InMemoryParentPasscodeStore()
        let storageKey = "timer-deadline"
        let timer = ParentPlayTimer(
            defaults: defaults,
            storageKey: storageKey,
            nowProvider: { now },
            passcodeStore: passcodeStore
        )

        XCTAssertFalse(timer.start(minutes: 30), "A child timer must never start without a parent passcode")
        XCTAssertFalse(timer.setPasscode("123"))
        XCTAssertFalse(timer.setPasscode("12a4"))
        XCTAssertTrue(timer.setPasscode("2468"))
        XCTAssertTrue(timer.verifyPasscode("2468"))
        XCTAssertFalse(timer.verifyPasscode("1357"))
        XCTAssertTrue(timer.start(minutes: 30))
        XCTAssertEqual(timer.remainingSeconds, 1_800)
        XCTAssertEqual(timer.statusText, "30 min remaining")

        let relaunchedTimer = ParentPlayTimer(
            defaults: defaults,
            storageKey: storageKey,
            nowProvider: { now },
            passcodeStore: passcodeStore
        )
        XCTAssertTrue(relaunchedTimer.hasLimit)
        XCTAssertTrue(relaunchedTimer.hasPasscode)
        XCTAssertFalse(relaunchedTimer.isLocked)
        XCTAssertEqual(relaunchedTimer.remainingSeconds, 1_800)

        now = now.addingTimeInterval(1_801)
        relaunchedTimer.refresh()
        XCTAssertTrue(relaunchedTimer.isLocked)
        XCTAssertEqual(relaunchedTimer.remainingSeconds, 0)
        XCTAssertEqual(relaunchedTimer.statusText, "Time is up")
    }

    func testParentPlayTimerRemovalKeepsPasscodeAndFullResetClearsIt() throws {
        let suiteName = "ParentPlayTimerResetTests.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        defer { defaults.removePersistentDomain(forName: suiteName) }

        let passcodeStore = InMemoryParentPasscodeStore()
        let timer = ParentPlayTimer(
            defaults: defaults,
            storageKey: "timer-deadline",
            nowProvider: { Date(timeIntervalSince1970: 1_800_000_000) },
            passcodeStore: passcodeStore
        )

        XCTAssertTrue(timer.setPasscode("8042"))
        XCTAssertTrue(timer.start(minutes: 15))
        timer.removeLimit()
        XCTAssertFalse(timer.hasLimit)
        XCTAssertFalse(timer.isLocked)
        XCTAssertTrue(timer.hasPasscode, "Removing one limit should keep future timer changes protected")
        XCTAssertTrue(timer.verifyPasscode("8042"))

        timer.resetAll()
        XCTAssertFalse(timer.hasLimit)
        XCTAssertFalse(timer.hasPasscode)
        XCTAssertFalse(timer.verifyPasscode("8042"))
        XCTAssertNil(defaults.object(forKey: "timer-deadline"))
    }

    func testParentPlayTimerClampsParentDurationToSupportedRange() throws {
        let suiteName = "ParentPlayTimerRangeTests.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        defer { defaults.removePersistentDomain(forName: suiteName) }

        var now = Date(timeIntervalSince1970: 1_800_000_000)
        let timer = ParentPlayTimer(
            defaults: defaults,
            storageKey: "timer-deadline",
            nowProvider: { now },
            passcodeStore: InMemoryParentPasscodeStore(passcode: "2468")
        )

        XCTAssertTrue(timer.start(minutes: 1))
        XCTAssertEqual(timer.remainingSeconds, ParentPlayTimer.minimumMinutes * 60)
        timer.removeLimit()

        XCTAssertTrue(timer.start(minutes: 999))
        XCTAssertEqual(timer.remainingSeconds, ParentPlayTimer.maximumMinutes * 60)
        now = now.addingTimeInterval(TimeInterval(61 * 60))
        timer.refresh()
        XCTAssertEqual(timer.statusText, "59 min remaining")
    }

    func testParentPlayTimerPublishesAtMinuteBoundariesInsteadOfEverySecond() throws {
        let suiteName = "ParentPlayTimerPublicationTests.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        defer { defaults.removePersistentDomain(forName: suiteName) }

        var now = Date(timeIntervalSince1970: 1_800_000_000)
        let timer = ParentPlayTimer(
            defaults: defaults,
            storageKey: "timer-deadline",
            nowProvider: { now },
            passcodeStore: InMemoryParentPasscodeStore(passcode: "2468")
        )
        XCTAssertTrue(timer.start(minutes: 15))

        var publications = 0
        let observation = timer.objectWillChange.sink { publications += 1 }
        now = now.addingTimeInterval(1)
        timer.refresh()
        XCTAssertEqual(timer.remainingSeconds, 899)
        XCTAssertEqual(timer.statusText, "15 min remaining")
        XCTAssertEqual(publications, 0)

        now = now.addingTimeInterval(59)
        timer.refresh()
        XCTAssertEqual(timer.remainingSeconds, 840)
        XCTAssertEqual(timer.statusText, "14 min remaining")
        XCTAssertEqual(publications, 1)
        withExtendedLifetime(observation) {}
    }

    func testDeferredParentPasscodeNeverTreatsLoadingOrKeychainFailureAsAbsent() throws {
        let suiteName = "ParentPlayTimerDeferredPasscodeTests.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        defer { defaults.removePersistentDomain(forName: suiteName) }

        let existingStore = InMemoryParentPasscodeStore(passcode: "2468")
        let existingTimer = ParentPlayTimer(
            defaults: defaults,
            storageKey: "existing-deadline",
            passcodeStore: existingStore,
            deferPasscodeLoad: true
        )
        XCTAssertEqual(existingTimer.passcodeAvailability, .loading)
        XCTAssertEqual(existingTimer.resolvePasscodeAvailabilityForParentAccess(), .present)
        XCTAssertTrue(existingTimer.hasPasscode)

        let unavailableStore = InMemoryParentPasscodeStore(
            passcode: "2468",
            unavailableStatus: errSecInteractionNotAllowed
        )
        let unavailableTimer = ParentPlayTimer(
            defaults: defaults,
            storageKey: "unavailable-deadline",
            passcodeStore: unavailableStore,
            deferPasscodeLoad: true
        )
        XCTAssertEqual(
            unavailableTimer.resolvePasscodeAvailabilityForParentAccess(),
            .unavailable
        )
        XCTAssertFalse(unavailableTimer.hasPasscode)
        XCTAssertFalse(unavailableTimer.start(minutes: 30))
    }

    private func temporaryTestDirectory(named name: String) -> URL {
        FileManager.default.temporaryDirectory
            .appendingPathComponent("MaxPuzzlesTests", isDirectory: true)
            .appendingPathComponent("\(name)-\(UUID().uuidString)", isDirectory: true)
    }

    private func assertRuntimeTileMatchesShippedAsset(
        _ art: DotPuzzleReferenceArt,
        file: StaticString = #filePath,
        line: UInt = #line
    ) throws {
        let tileName = DotSemanticMaskHitTester.tileAssetName(for: art)
        let shippedTile = try XCTUnwrap(
            UIImage(named: tileName)?.cgImage,
            "Missing direct tile \(tileName)",
            file: file,
            line: line
        )
        let runtimeTile = try XCTUnwrap(
            DotSemanticMaskHitTester.croppedImage(for: art)?.cgImage,
            "Runtime could not decode direct tile \(tileName)",
            file: file,
            line: line
        )
        XCTAssertEqual(
            try rgbaPixels(of: runtimeTile, file: file, line: line),
            try rgbaPixels(of: shippedTile, file: file, line: line),
            "Runtime decode changed direct-tile pixels: \(tileName)",
            file: file,
            line: line
        )
    }

    private func rgbaPixels(
        of image: CGImage,
        file: StaticString = #filePath,
        line: UInt = #line
    ) throws -> [UInt8] {
        var rgba = [UInt8](repeating: 0, count: image.width * image.height * 4)
        try rgba.withUnsafeMutableBytes { bytes in
            let context = try XCTUnwrap(
                CGContext(
                    data: bytes.baseAddress,
                    width: image.width,
                    height: image.height,
                    bitsPerComponent: 8,
                    bytesPerRow: image.width * 4,
                    space: CGColorSpaceCreateDeviceRGB(),
                    bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
                ),
                file: file,
                line: line
            )
            context.interpolationQuality = .none
            context.draw(image, in: CGRect(x: 0, y: 0, width: image.width, height: image.height))
        }
        return rgba
    }

    private func semanticSwatch(
        containing token: String,
        in plan: DotSemanticColourPlan,
        file: StaticString = #filePath,
        line: UInt = #line
    ) throws -> DotSemanticColourSwatch {
        try XCTUnwrap(
            plan.swatches.first { $0.name.localizedCaseInsensitiveContains(token) },
            "Missing semantic giraffe colour containing '\(token)'",
            file: file,
            line: line
        )
    }

    private func assertColouringSnapshot(
        _ actual: DotColouringSnapshot,
        equals expected: DotColouringSnapshot,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        XCTAssertEqual(actual.tapFilledRegionIDs, expected.tapFilledRegionIDs, file: file, line: line)
        XCTAssertEqual(actual.strokes.count, expected.strokes.count, file: file, line: line)
        for (actualStroke, expectedStroke) in zip(actual.strokes, expected.strokes) {
            XCTAssertEqual(actualStroke.id, expectedStroke.id, file: file, line: line)
            XCTAssertEqual(actualStroke.regionID, expectedStroke.regionID, file: file, line: line)
            XCTAssertEqual(actualStroke.swatchID, expectedStroke.swatchID, file: file, line: line)
            XCTAssertEqual(
                actualStroke.normalizedLineWidth,
                expectedStroke.normalizedLineWidth,
                accuracy: 0.000_000_001,
                file: file,
                line: line
            )
            XCTAssertEqual(actualStroke.points.count, expectedStroke.points.count, file: file, line: line)
            for (actualPoint, expectedPoint) in zip(actualStroke.points, expectedStroke.points) {
                XCTAssertEqual(actualPoint.x, expectedPoint.x, accuracy: 0.000_000_001, file: file, line: line)
                XCTAssertEqual(actualPoint.y, expectedPoint.y, accuracy: 0.000_000_001, file: file, line: line)
            }
        }
    }

    private func rgbComponents(
        _ hex: String,
        file: StaticString = #filePath,
        line: UInt = #line
    ) throws -> (red: Int, green: Int, blue: Int) {
        let value = try XCTUnwrap(
            UInt32(hex, radix: 16),
            "Invalid six-digit RGB value '\(hex)'",
            file: file,
            line: line
        )
        return (
            red: Int((value >> 16) & 0xff),
            green: Int((value >> 8) & 0xff),
            blue: Int(value & 0xff)
        )
    }

    private func sampledAlphaCoverage(
        of image: UIImage,
        file: StaticString = #filePath,
        line: UInt = #line
    ) throws -> (visible: Int, total: Int) {
        let source = try XCTUnwrap(image.cgImage, "Mask asset has no CGImage", file: file, line: line)

        // A small render is enough to catch empty or accidentally opaque tiles while keeping this
        // exhaustive 84-picture check quick on CI and the simulator.
        let sampleSide = 96
        var rgba = [UInt8](repeating: 0, count: sampleSide * sampleSide * 4)
        try rgba.withUnsafeMutableBytes { bytes in
            let context = try XCTUnwrap(
                CGContext(
                    data: bytes.baseAddress,
                    width: sampleSide,
                    height: sampleSide,
                    bitsPerComponent: 8,
                    bytesPerRow: sampleSide * 4,
                    space: CGColorSpaceCreateDeviceRGB(),
                    bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
                ),
                "Could not inspect mask pixels",
                file: file,
                line: line
            )
            context.interpolationQuality = .high
            context.draw(source, in: CGRect(x: 0, y: 0, width: sampleSide, height: sampleSide))
        }
        let visible = stride(from: 3, to: rgba.count, by: 4).reduce(into: 0) { count, index in
            if rgba[index] > 8 { count += 1 }
        }
        return (visible, sampleSide * sampleSide)
    }
}

private final class InMemoryParentPasscodeStore: ParentPasscodeStoring {
    private var passcode: String?
    var unavailableStatus: OSStatus?

    init(passcode: String? = nil, unavailableStatus: OSStatus? = nil) {
        self.passcode = passcode
        self.unavailableStatus = unavailableStatus
    }

    func loadPasscode() -> ParentPasscodeLoadResult {
        if let unavailableStatus { return .unavailable(unavailableStatus) }
        if let passcode { return .found(passcode) }
        return .missing
    }

    func savePasscode(_ passcode: String) -> Bool {
        self.passcode = passcode
        return true
    }

    func removePasscode() {
        passcode = nil
    }
}
