import CoreGraphics
import Foundation

enum StrokeValidationResult: Equatable {
    case ready
    case advanced(progress: CGFloat)
    case wrongStart
    case offTrack
    case wrongDirection
    case belowBaseline
    case incomplete
    case complete
}

/// Validates one handwriting stroke against an ordered polyline.
///
/// The validator deliberately scores formation rather than visual similarity: a trace must begin
/// near the taught start, move forward through a forgiving corridor, and finish near the endpoint.
struct LetterPathValidator {
    private let stroke: LetterStroke
    private let startTolerance: CGFloat
    private let corridorTolerance: CGFloat
    private let endTolerance: CGFloat
    private let reverseTolerance: CGFloat
    private let maximumForwardJump: CGFloat
    private let writingBaseline: CGFloat
    private let baselineTolerance: CGFloat
    private let enforcesBaseline: Bool
    private let allowsDescender: Bool

    private let segmentLengths: [CGFloat]
    private let cumulativeLengths: [CGFloat]
    private let totalLength: CGFloat

    private(set) var progress: CGFloat = 0
    private(set) var hasStarted = false
    private var lastAcceptedPoint: LetterPoint?

    init(
        stroke: LetterStroke,
        startTolerance: CGFloat = 0.13,
        corridorTolerance: CGFloat = 0.105,
        endTolerance: CGFloat = 0.14,
        reverseTolerance: CGFloat = 0.055,
        maximumForwardJump: CGFloat = 0.28,
        writingBaseline: CGFloat = 0.82,
        baselineTolerance: CGFloat = 0.06,
        enforcesBaseline: Bool = true
    ) {
        self.stroke = stroke
        self.startTolerance = startTolerance
        self.corridorTolerance = corridorTolerance
        self.endTolerance = endTolerance
        self.reverseTolerance = reverseTolerance
        self.maximumForwardJump = maximumForwardJump
        self.writingBaseline = writingBaseline
        self.baselineTolerance = baselineTolerance
        self.enforcesBaseline = enforcesBaseline
        // A stroke that is taught below the line (g, j, p, q, y, and f) must keep its
        // descender space. Other strokes get a forgiving buffer for natural Pencil wobble.
        allowsDescender = stroke.points.contains { $0.y > writingBaseline + baselineTolerance }

        let lengths = zip(stroke.points, stroke.points.dropFirst()).map { $0.distance(to: $1) }
        segmentLengths = lengths

        var cumulative: [CGFloat] = [0]
        for length in lengths {
            cumulative.append(cumulative.last! + length)
        }
        cumulativeLengths = cumulative
        totalLength = cumulative.last ?? 0
    }

    mutating func begin(at point: LetterPoint) -> StrokeValidationResult {
        guard point.distance(to: stroke.start) <= startTolerance else {
            return .wrongStart
        }

        hasStarted = true
        progress = 0
        lastAcceptedPoint = point
        return .ready
    }

    mutating func add(_ point: LetterPoint) -> StrokeValidationResult {
        guard hasStarted else { return .wrongStart }

        if enforcesBaseline, !allowsDescender, point.y > writingBaseline + baselineTolerance {
            return .belowBaseline
        }

        if stroke.isDot || stroke.points.count == 1 || totalLength == 0 {
            return point.distance(to: stroke.start) <= corridorTolerance ? .advanced(progress: 1) : .offTrack
        }

        let travelled = lastAcceptedPoint?.distance(to: point) ?? 0
        let expectedAdvance = travelled / totalLength
        let preferredProgress = min(1, progress + expectedAdvance)
        let localStart = max(0, progress - reverseTolerance)
        // A broad fixed look-ahead can snap a slightly wobbly point onto a later overlapping
        // downstroke (notably the retraces in m, n and h), then reject the child's next point as
        // backwards. Scale the search window to the actual movement while retaining a generous
        // floor for normal event coalescing and the existing cap for genuinely large moves.
        let forwardAllowance = min(
            maximumForwardJump,
            max(0.08, expectedAdvance * 2.5)
        )
        let localEnd = min(1, progress + forwardAllowance)

        guard let projection = closestProjection(
            to: point,
            progressRange: localStart...localEnd,
            preferredProgress: preferredProgress
        ) else {
            return .offTrack
        }

        guard projection.distance <= corridorTolerance else {
            if let earlier = closestProjection(
                to: point,
                progressRange: 0...max(0, progress - reverseTolerance),
                preferredProgress: nil
            ),
               earlier.distance <= corridorTolerance {
                return .wrongDirection
            }
            return .offTrack
        }

        guard projection.progress + reverseTolerance >= progress else {
            return .wrongDirection
        }

        progress = max(progress, projection.progress)
        lastAcceptedPoint = point
        return .advanced(progress: progress)
    }

    mutating func end(at point: LetterPoint) -> StrokeValidationResult {
        guard hasStarted else { return .wrongStart }

        if stroke.isDot || totalLength == 0 {
            hasStarted = false
            return point.distance(to: stroke.start) <= startTolerance ? .complete : .incomplete
        }

        let finalResult = add(point)
        hasStarted = false

        if progress >= 0.86 && point.distance(to: stroke.end) <= endTolerance {
            progress = 1
            return .complete
        }

        switch finalResult {
        case .belowBaseline, .wrongDirection, .offTrack:
            return finalResult
        default:
            break
        }

        return .incomplete
    }

    private func closestProjection(
        to point: LetterPoint,
        progressRange: ClosedRange<CGFloat>,
        preferredProgress: CGFloat?
    ) -> (distance: CGFloat, progress: CGFloat)? {
        guard !segmentLengths.isEmpty, totalLength > 0 else { return nil }

        var best: (distance: CGFloat, progress: CGFloat)?

        for index in segmentLengths.indices {
            let segmentStartProgress = cumulativeLengths[index] / totalLength
            let segmentEndProgress = cumulativeLengths[index + 1] / totalLength

            guard segmentEndProgress >= progressRange.lowerBound,
                  segmentStartProgress <= progressRange.upperBound else {
                continue
            }

            let start = stroke.points[index]
            let end = stroke.points[index + 1]
            let dx = end.x - start.x
            let dy = end.y - start.y
            let squaredLength = dx * dx + dy * dy
            guard squaredLength > 0 else { continue }

            let rawAmount = ((point.x - start.x) * dx + (point.y - start.y) * dy) / squaredLength
            let amount = min(max(rawAmount, 0), 1)
            let projected = LetterPoint(x: start.x + dx * amount, y: start.y + dy * amount)
            let distance = point.distance(to: projected)
            let projectedLength = cumulativeLengths[index] + segmentLengths[index] * amount
            let projectedProgress = projectedLength / totalLength

            guard progressRange.contains(projectedProgress) else { continue }

            let isCloser = best == nil || distance < best!.distance - 0.002
            let isEquivalentDistance = best.map { abs(distance - $0.distance) <= 0.002 } ?? false
            let isCloserToExpectedProgress: Bool
            if let preferredProgress, let best {
                isCloserToExpectedProgress = abs(projectedProgress - preferredProgress)
                    < abs(best.progress - preferredProgress)
            } else {
                isCloserToExpectedProgress = false
            }

            if isCloser || (isEquivalentDistance && isCloserToExpectedProgress) {
                best = (distance, projectedProgress)
            }
        }

        return best
    }
}

/// The shared transform chosen by a child during a blank-canvas recall round.
///
/// The first touch is the invariant point: it establishes where the authored first start belongs,
/// and the completed stroke establishes one uniform scale for the whole glyph. The transform
/// deliberately preserves rotation and aspect ratio so Fly Solo forgives position and letter size
/// while still teaching the authored orientation and relative placement of later strokes.
struct LetterRecallTransform: Equatable, Sendable {
    static let minimumScale: CGFloat = 0.45
    static let maximumScale: CGFloat = 1.55

    let guideAnchor: LetterPoint
    let childAnchor: LetterPoint
    let scale: CGFloat

    func apply(_ point: LetterPoint) -> LetterPoint {
        LetterPoint(
            x: childAnchor.x + (point.x - guideAnchor.x) * scale,
            y: childAnchor.y + (point.y - guideAnchor.y) * scale
        )
    }
}

struct ScaleAdaptiveStrokeMatch: Equatable {
    let validation: StrokeValidationResult
    let transform: LetterRecallTransform?
}

/// Judges a completed Fly Solo stroke after fitting the child's chosen size.
///
/// Guided rounds can reject a point as soon as it leaves their visible trail. Fly Solo cannot do
/// that fairly because its trail and endpoint are hidden. It therefore captures the whole gesture,
/// fits a translation plus uniform scale, then checks the remembered shape and direction. Rotation
/// and mirroring are never fitted, so materially different formations are still rejected.
enum ScaleAdaptiveStrokeMatcher {
    private static let startTolerance: CGFloat = 0.13
    private static let sampleCount = 33

    static func expectedStart(
        for stroke: LetterStroke,
        transform: LetterRecallTransform?
    ) -> LetterPoint {
        transform?.apply(stroke.start) ?? stroke.start
    }

    static func canBegin(
        at point: LetterPoint,
        stroke: LetterStroke,
        transform: LetterRecallTransform?
    ) -> Bool {
        guard let transform else { return true }
        let scale = max(transform.scale, 0.75)
        return point.distance(to: expectedStart(for: stroke, transform: transform))
            <= startTolerance * scale
    }

    static func match(
        trace sourceTrace: [LetterPoint],
        stroke: LetterStroke,
        glyphOrigin: LetterPoint,
        transform existingTransform: LetterRecallTransform?
    ) -> ScaleAdaptiveStrokeMatch {
        let trace = removingDuplicateNeighbours(from: sourceTrace)
        guard let first = trace.first else {
            return ScaleAdaptiveStrokeMatch(validation: .incomplete, transform: existingTransform)
        }
        if existingTransform != nil,
           !canBegin(at: first, stroke: stroke, transform: existingTransform) {
            return ScaleAdaptiveStrokeMatch(validation: .wrongStart, transform: existingTransform)
        }

        if stroke.isDot || stroke.length == 0 {
            let resolvedTransform = existingTransform ?? LetterRecallTransform(
                guideAnchor: glyphOrigin,
                childAnchor: first,
                scale: 1
            )
            let expected = resolvedTransform.apply(stroke.start)
            let tolerance = startTolerance * max(resolvedTransform.scale, 0.75)
            let stayedNearDot = trace.allSatisfy { $0.distance(to: expected) <= tolerance }
            return ScaleAdaptiveStrokeMatch(
                validation: stayedNearDot ? .complete : .offTrack,
                transform: stayedNearDot ? resolvedTransform : existingTransform
            )
        }

        guard trace.count >= 3 else {
            return ScaleAdaptiveStrokeMatch(validation: .incomplete, transform: existingTransform)
        }

        let guideSamples = (0..<sampleCount).map {
            stroke.point(at: CGFloat($0) / CGFloat(sampleCount - 1))
        }
        let traceSamples = resample(trace, count: sampleCount)

        let resolvedTransform: LetterRecallTransform
        if let existingTransform {
            resolvedTransform = existingTransform
        } else {
            let scale = fittedScale(guide: guideSamples, trace: traceSamples)
            guard LetterRecallTransform.minimumScale...LetterRecallTransform.maximumScale ~= scale else {
                return ScaleAdaptiveStrokeMatch(validation: .offTrack, transform: nil)
            }

            // The child's first touch is invariant. Every later authored point is scaled from the
            // glyph's taught first start and translated to that child-chosen anchor.
            let childAnchor = LetterPoint(
                x: first.x - (stroke.start.x - glyphOrigin.x) * scale,
                y: first.y - (stroke.start.y - glyphOrigin.y) * scale
            )
            resolvedTransform = LetterRecallTransform(
                guideAnchor: glyphOrigin,
                childAnchor: childAnchor,
                scale: scale
            )
        }

        let expectedSamples = guideSamples.map(resolvedTransform.apply)
        let deviations = zip(traceSamples, expectedSamples).map { $0.distance(to: $1) }
        let averageDeviation = deviations.reduce(0, +) / CGFloat(deviations.count)
        let sortedDeviations = deviations.sorted()
        let highDeviation = sortedDeviations[min(
            sortedDeviations.count - 1,
            Int(CGFloat(sortedDeviations.count - 1) * 0.90)
        )]
        let endpointDeviation = traceSamples.last!.distance(to: expectedSamples.last!)
        let toleranceScale = max(resolvedTransform.scale, 0.75)
        let averageTolerance = 0.13 * toleranceScale
        let highTolerance = 0.22 * toleranceScale
        let endpointTolerance = 0.20 * toleranceScale

        if startsInWrongDirection(trace: traceSamples, expected: expectedSamples) {
            return ScaleAdaptiveStrokeMatch(
                validation: .wrongDirection,
                transform: existingTransform
            )
        }

        let expectedLength = stroke.length * resolvedTransform.scale
        let tracedLength = polylineLength(trace)
        guard tracedLength >= expectedLength * 0.52 else {
            return ScaleAdaptiveStrokeMatch(
                validation: .incomplete,
                transform: existingTransform
            )
        }

        guard averageDeviation <= averageTolerance, highDeviation <= highTolerance else {
            return ScaleAdaptiveStrokeMatch(
                validation: .offTrack,
                transform: existingTransform
            )
        }

        guard endpointDeviation <= endpointTolerance else {
            return ScaleAdaptiveStrokeMatch(
                validation: .incomplete,
                transform: existingTransform
            )
        }

        return ScaleAdaptiveStrokeMatch(
            validation: .complete,
            transform: resolvedTransform
        )
    }

    private static func fittedScale(
        guide: [LetterPoint],
        trace: [LetterPoint]
    ) -> CGFloat {
        guard let guideStart = guide.first, let traceStart = trace.first else { return 1 }

        var numerator: CGFloat = 0
        var denominator: CGFloat = 0
        for (guidePoint, tracePoint) in zip(guide, trace) {
            let guideX = guidePoint.x - guideStart.x
            let guideY = guidePoint.y - guideStart.y
            let traceX = tracePoint.x - traceStart.x
            let traceY = tracePoint.y - traceStart.y
            numerator += guideX * traceX + guideY * traceY
            denominator += guideX * guideX + guideY * guideY
        }

        guard denominator > 0.000_001 else { return 1 }
        return numerator / denominator
    }

    private static func startsInWrongDirection(
        trace: [LetterPoint],
        expected: [LetterPoint]
    ) -> Bool {
        guard trace.count > 6, expected.count == trace.count else { return false }
        let index = max(2, Int(CGFloat(trace.count - 1) * 0.18))
        let traceX = trace[index].x - trace[0].x
        let traceY = trace[index].y - trace[0].y
        let expectedX = expected[index].x - expected[0].x
        let expectedY = expected[index].y - expected[0].y
        let lengths = hypot(traceX, traceY) * hypot(expectedX, expectedY)
        guard lengths > 0.000_1 else { return false }
        return (traceX * expectedX + traceY * expectedY) / lengths < -0.10
    }

    private static func resample(_ points: [LetterPoint], count: Int) -> [LetterPoint] {
        guard count > 1, points.count > 1 else {
            return Array(repeating: points.first ?? LetterPoint(x: 0, y: 0), count: max(count, 1))
        }

        let lengths = zip(points, points.dropFirst()).map { $0.distance(to: $1) }
        let total = lengths.reduce(0, +)
        guard total > 0.000_001 else {
            return Array(repeating: points[0], count: count)
        }

        var result: [LetterPoint] = []
        result.reserveCapacity(count)
        var segmentIndex = 0
        var segmentStartDistance: CGFloat = 0

        for sample in 0..<count {
            let target = total * CGFloat(sample) / CGFloat(count - 1)
            while segmentIndex < lengths.count - 1,
                  segmentStartDistance + lengths[segmentIndex] < target {
                segmentStartDistance += lengths[segmentIndex]
                segmentIndex += 1
            }

            let segmentLength = lengths[segmentIndex]
            let amount = segmentLength > 0
                ? (target - segmentStartDistance) / segmentLength
                : 0
            result.append(.interpolate(
                from: points[segmentIndex],
                to: points[segmentIndex + 1],
                amount: min(max(amount, 0), 1)
            ))
        }

        return result
    }

    private static func removingDuplicateNeighbours(
        from points: [LetterPoint]
    ) -> [LetterPoint] {
        var result: [LetterPoint] = []
        result.reserveCapacity(points.count)
        for point in points where result.last?.distance(to: point) ?? .greatestFiniteMagnitude > 0.002 {
            result.append(point)
        }
        return result
    }

    private static func polylineLength(_ points: [LetterPoint]) -> CGFloat {
        zip(points, points.dropFirst()).reduce(0) { $0 + $1.0.distance(to: $1.1) }
    }
}
