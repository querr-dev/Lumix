#!/usr/bin/env swift
import AppKit
import CoreGraphics
import Foundation

func renderBackground(scale: CGFloat, outputPath: String) {
    let logicalW: CGFloat = 640
    let logicalH: CGFloat = 400
    let pixelW = Int(logicalW * scale)
    let pixelH = Int(logicalH * scale)

    guard let rep = NSBitmapImageRep(
        bitmapDataPlanes: nil,
        pixelsWide: pixelW,
        pixelsHigh: pixelH,
        bitsPerSample: 8,
        samplesPerPixel: 4,
        hasAlpha: true,
        isPlanar: false,
        colorSpaceName: .deviceRGB,
        bytesPerRow: 0,
        bitsPerPixel: 0
    ) else {
        fatalError("Failed to create bitmap rep")
    }
    rep.size = NSSize(width: logicalW, height: logicalH)

    NSGraphicsContext.saveGraphicsState()
    guard let nsCtx = NSGraphicsContext(bitmapImageRep: rep) else {
        fatalError("Failed to create graphics context")
    }
    NSGraphicsContext.current = nsCtx
    let ctx = nsCtx.cgContext
    ctx.interpolationQuality = .high
    ctx.setAllowsAntialiasing(true)
    ctx.setShouldAntialias(true)

    let colorSpace = CGColorSpaceCreateDeviceRGB()

    // 1. Clean soft light Lumix lavender-white gradient (#F8F6FD -> #EFEAF9 -> #E8E1F6)
    let bgColors = [
        CGColor(colorSpace: colorSpace, components: [0.973, 0.965, 0.992, 1.0])!, // #F8F6FD
        CGColor(colorSpace: colorSpace, components: [0.937, 0.918, 0.976, 1.0])!, // #EFEAF9
        CGColor(colorSpace: colorSpace, components: [0.910, 0.882, 0.965, 1.0])!, // #E8E1F6
    ] as CFArray
    if let bgGrad = CGGradient(colorsSpace: colorSpace, colors: bgColors, locations: [0.0, 0.55, 1.0]) {
        ctx.drawLinearGradient(
            bgGrad,
            start: CGPoint(x: 0, y: logicalH),
            end: CGPoint(x: logicalW, y: 0),
            options: []
        )
    }

    // 2. Subtle ambient radial lavender glow in the center
    let glowColors = [
        CGColor(colorSpace: colorSpace, components: [0.56, 0.36, 0.95, 0.10])!,
        CGColor(colorSpace: colorSpace, components: [0.56, 0.36, 0.95, 0.0])!,
    ] as CFArray
    if let glow = CGGradient(colorsSpace: colorSpace, colors: glowColors, locations: [0.0, 1.0]) {
        ctx.drawRadialGradient(
            glow,
            startCenter: CGPoint(x: logicalW * 0.5, y: logicalH * 0.48),
            startRadius: 0,
            endCenter: CGPoint(x: logicalW * 0.5, y: logicalH * 0.48),
            endRadius: 270,
            options: [.drawsBeforeStartLocation]
        )
    }

    // 3. Pure solid-fill puffy Material 3 Expressive scalloped shapes along the edges (zero strokes)
    func drawScallopFill(center: CGPoint, outerR: CGFloat, innerR: CGFloat, lobes: Int, color: CGColor) {
        let path = CGMutablePath()
        let steps = lobes * 36
        for i in 0...steps {
            let t = CGFloat(i) / CGFloat(steps) * 2.0 * .pi
            let r = (outerR + innerR) / 2.0 + (outerR - innerR) / 2.0 * cos(CGFloat(lobes) * t)
            let x = center.x + r * cos(t)
            let y = center.y + r * sin(t)
            if i == 0 {
                path.move(to: CGPoint(x: x, y: y))
            } else {
                path.addLine(to: CGPoint(x: x, y: y))
            }
        }
        path.closeSubpath()
        ctx.saveGState()
        ctx.addPath(path)
        ctx.setFillColor(color)
        ctx.fillPath()
        ctx.restoreGState()
    }

    drawScallopFill(
        center: CGPoint(x: 590, y: 105),
        outerR: 132,
        innerR: 112,
        lobes: 9,
        color: CGColor(colorSpace: colorSpace, components: [0.51, 0.34, 0.88, 0.085])!
    )
    drawScallopFill(
        center: CGPoint(x: 42, y: 342),
        outerR: 96,
        innerR: 80,
        lobes: 6,
        color: CGColor(colorSpace: colorSpace, components: [0.51, 0.34, 0.88, 0.07])!
    )
    drawScallopFill(
        center: CGPoint(x: 84, y: 42),
        outerR: 62,
        innerR: 52,
        lobes: 12,
        color: CGColor(colorSpace: colorSpace, components: [0.80, 0.45, 0.68, 0.07])!
    )

    // 4. Signature soft wavy lavender-to-rose accent line at bottom
    let wavePath = CGMutablePath()
    let waveY: CGFloat = 34
    let waveStartX: CGFloat = 140
    let waveEndX: CGFloat = 500
    for i in 0...160 {
        let f = CGFloat(i) / 160.0
        let x = waveStartX + (waveEndX - waveStartX) * f
        let y = waveY + sin(f * 6.0 * .pi) * 6.0
        if i == 0 {
            wavePath.move(to: CGPoint(x: x, y: y))
        } else {
            wavePath.addLine(to: CGPoint(x: x, y: y))
        }
    }
    ctx.saveGState()
    ctx.addPath(wavePath)
    ctx.setLineWidth(2.4)
    ctx.setLineCap(.round)
    ctx.replacePathWithStrokedPath()
    ctx.clip()
    let waveColors = [
        CGColor(colorSpace: colorSpace, components: [0.48, 0.24, 0.92, 0.0])!,
        CGColor(colorSpace: colorSpace, components: [0.48, 0.24, 0.92, 0.35])!,
        CGColor(colorSpace: colorSpace, components: [0.78, 0.38, 0.66, 0.35])!,
        CGColor(colorSpace: colorSpace, components: [0.78, 0.38, 0.66, 0.0])!,
    ] as CFArray
    if let waveGrad = CGGradient(colorsSpace: colorSpace, colors: waveColors, locations: [0.0, 0.25, 0.75, 1.0]) {
        ctx.drawLinearGradient(waveGrad, start: CGPoint(x: waveStartX, y: waveY), end: CGPoint(x: waveEndX, y: waveY), options: [])
    }
    ctx.restoreGState()

    // 5. Two clean cohesive light squircle cards framing BOTH icon and Finder's black label naturally
    let iconCenterY: CGFloat = logicalH - 225.0
    for cx in [CGFloat(175), CGFloat(465)] {
        let cardW: CGFloat = 152
        let cardH: CGFloat = 170
        let cardRect = CGRect(x: cx - cardW / 2.0, y: iconCenterY - 94, width: cardW, height: cardH)
        let cardPath = CGPath(roundedRect: cardRect, cornerWidth: 30, cornerHeight: 30, transform: nil)
        ctx.saveGState()
        ctx.setShadow(offset: CGSize(width: 0, height: -4), blur: 18, color: CGColor(colorSpace: colorSpace, components: [0.22, 0.14, 0.42, 0.08])!)
        ctx.addPath(cardPath)
        ctx.setFillColor(CGColor(colorSpace: colorSpace, components: [1.0, 1.0, 1.0, 0.72])!)
        ctx.fillPath()
        ctx.restoreGState()

        ctx.saveGState()
        ctx.addPath(cardPath)
        ctx.setStrokeColor(CGColor(colorSpace: colorSpace, components: [0.48, 0.34, 0.80, 0.16])!)
        ctx.setLineWidth(1.0)
        ctx.strokePath()
        ctx.restoreGState()
    }

    // 6. Center modern purple-to-rose arrow pointing right
    let arrowStartX: CGFloat = 282
    let arrowEndX: CGFloat = 358
    let arrowY = iconCenterY - 6

    let arrowPath = CGMutablePath()
    arrowPath.move(to: CGPoint(x: arrowStartX, y: arrowY))
    arrowPath.addLine(to: CGPoint(x: arrowEndX - 6, y: arrowY))
    arrowPath.move(to: CGPoint(x: arrowEndX - 20, y: arrowY + 15))
    arrowPath.addLine(to: CGPoint(x: arrowEndX, y: arrowY))
    arrowPath.addLine(to: CGPoint(x: arrowEndX - 20, y: arrowY - 15))

    ctx.saveGState()
    ctx.addPath(arrowPath)
    ctx.setLineWidth(5.0)
    ctx.setLineCap(.round)
    ctx.setLineJoin(.round)
    ctx.replacePathWithStrokedPath()
    ctx.clip()
    let arrowColors = [
        CGColor(colorSpace: colorSpace, components: [0.482, 0.184, 0.969, 1.0])!, // #7B2FF7
        CGColor(colorSpace: colorSpace, components: [0.722, 0.369, 0.659, 1.0])!, // #B85EA8
    ] as CFArray
    if let aGrad = CGGradient(colorsSpace: colorSpace, colors: arrowColors, locations: [0.0, 1.0]) {
        ctx.drawLinearGradient(
            aGrad,
            start: CGPoint(x: arrowStartX, y: arrowY),
            end: CGPoint(x: arrowEndX, y: arrowY),
            options: []
        )
    }
    ctx.restoreGState()

    // 7. Crisp dark plum-indigo header text at top
    let titleStyle = NSMutableParagraphStyle()
    titleStyle.alignment = .center

    let titleAttrs: [NSAttributedString.Key: Any] = [
        .font: NSFont.systemFont(ofSize: 28, weight: .bold),
        .foregroundColor: NSColor(calibratedRed: 0.122, green: 0.098, blue: 0.200, alpha: 1.0), // #1F1933
        .paragraphStyle: titleStyle,
    ]
    let subtitleAttrs: [NSAttributedString.Key: Any] = [
        .font: NSFont.systemFont(ofSize: 13.5, weight: .medium),
        .foregroundColor: NSColor(calibratedRed: 0.357, green: 0.322, blue: 0.447, alpha: 0.92), // #5B5272
        .paragraphStyle: titleStyle,
    ]

    let titleStr = NSAttributedString(string: "Install Lumix", attributes: titleAttrs)
    titleStr.draw(in: NSRect(x: 40, y: logicalH - 68, width: logicalW - 80, height: 38))

    let subtitleStr = NSAttributedString(string: "Drag Lumix to Applications to install", attributes: subtitleAttrs)
    subtitleStr.draw(in: NSRect(x: 40, y: logicalH - 96, width: logicalW - 80, height: 24))

    NSGraphicsContext.restoreGraphicsState()

    guard let pngData = rep.representation(using: .png, properties: [:]) else {
        fatalError("Failed to encode PNG")
    }
    try! pngData.write(to: URL(fileURLWithPath: outputPath))
}

let args = CommandLine.arguments
let outDir = args.count > 1 ? args[1] : "."
renderBackground(scale: 1.0, outputPath: "\(outDir)/dmg-background-1x.png")
renderBackground(scale: 2.0, outputPath: "\(outDir)/dmg-background-2x.png")
print("Generated DMG backgrounds in \(outDir)")
