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

    // 1. Base dark purple-indigo gradient matching docs/assets/banner.png (#110E1B -> #191428)
    let bgColors = [
        CGColor(colorSpace: colorSpace, components: [0.067, 0.055, 0.106, 1.0])!, // #110E1B
        CGColor(colorSpace: colorSpace, components: [0.098, 0.078, 0.157, 1.0])!, // #191428
        CGColor(colorSpace: colorSpace, components: [0.075, 0.059, 0.118, 1.0])!, // #130F1E
    ] as CFArray
    if let bgGrad = CGGradient(colorsSpace: colorSpace, colors: bgColors, locations: [0.0, 0.55, 1.0]) {
        ctx.drawLinearGradient(
            bgGrad,
            start: CGPoint(x: 0, y: logicalH),
            end: CGPoint(x: logicalW, y: 0),
            options: []
        )
    }

    // 2. Subtle ambient radial lavender glow in the center-top
    let glowColors = [
        CGColor(colorSpace: colorSpace, components: [0.58, 0.48, 0.85, 0.16])!,
        CGColor(colorSpace: colorSpace, components: [0.58, 0.48, 0.85, 0.0])!,
    ] as CFArray
    if let glow = CGGradient(colorsSpace: colorSpace, colors: glowColors, locations: [0.0, 1.0]) {
        ctx.drawRadialGradient(
            glow,
            startCenter: CGPoint(x: logicalW * 0.5, y: logicalH * 0.52),
            startRadius: 0,
            endCenter: CGPoint(x: logicalW * 0.5, y: logicalH * 0.52),
            endRadius: 280,
            options: [.drawsBeforeStartLocation]
        )
    }

    // 3. Material 3 Expressive scalloped flower watermark (right side, matching banner.png)
    func drawScallop(center: CGPoint, outerR: CGFloat, innerR: CGFloat, lobes: Int, fillAlpha: CGFloat, strokeAlpha: CGFloat) {
        let path = CGMutablePath()
        let steps = lobes * 32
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
        ctx.setFillColor(CGColor(colorSpace: colorSpace, components: [0.165, 0.133, 0.255, fillAlpha])!)
        ctx.fillPath()
        ctx.addPath(path)
        ctx.setStrokeColor(CGColor(colorSpace: colorSpace, components: [0.49, 0.42, 0.68, strokeAlpha])!)
        ctx.setLineWidth(1.2)
        ctx.strokePath()
        ctx.restoreGState()
    }
    drawScallop(center: CGPoint(x: 565, y: 120), outerR: 135, innerR: 112, lobes: 8, fillAlpha: 0.55, strokeAlpha: 0.28)
    drawScallop(center: CGPoint(x: 65, y: 340), outerR: 92, innerR: 78, lobes: 8, fillAlpha: 0.30, strokeAlpha: 0.16)

    // 4. Signature wavy lavender-to-rose accent line at bottom (matching banner.png)
    let wavePath = CGMutablePath()
    let waveY: CGFloat = 40
    let waveStartX: CGFloat = 140
    let waveEndX: CGFloat = 560
    for i in 0...160 {
        let f = CGFloat(i) / 160.0
        let x = waveStartX + (waveEndX - waveStartX) * f
        let y = waveY + sin(f * 6.0 * .pi) * 7.5
        if i == 0 {
            wavePath.move(to: CGPoint(x: x, y: y))
        } else {
            wavePath.addLine(to: CGPoint(x: x, y: y))
        }
    }
    ctx.saveGState()
    ctx.addPath(wavePath)
    ctx.setLineWidth(2.2)
    ctx.setLineCap(.round)
    ctx.replacePathWithStrokedPath()
    ctx.clip()
    let waveColors = [
        CGColor(colorSpace: colorSpace, components: [0.55, 0.47, 0.80, 0.0])!,
        CGColor(colorSpace: colorSpace, components: [0.64, 0.56, 0.88, 0.55])!,
        CGColor(colorSpace: colorSpace, components: [0.85, 0.62, 0.74, 0.55])!,
        CGColor(colorSpace: colorSpace, components: [0.85, 0.62, 0.74, 0.0])!,
    ] as CFArray
    if let waveGrad = CGGradient(colorsSpace: colorSpace, colors: waveColors, locations: [0.0, 0.25, 0.75, 1.0]) {
        ctx.drawLinearGradient(waveGrad, start: CGPoint(x: waveStartX, y: waveY), end: CGPoint(x: waveEndX, y: waveY), options: [])
    }
    ctx.restoreGState()

    // 5. Subtle rounded icon pedestals behind Lumix.app (x=175) and Applications (x=465)
    // Note: AppKit/CoreGraphics y=0 is bottom, Finder y=0 is top!
    // Finder icon center at y=225 => CoreGraphics y = 400 - 225 = 175
    let iconCenterY: CGFloat = logicalH - 225.0
    for cx in [CGFloat(175), CGFloat(465)] {
        let rect = CGRect(x: cx - 72, y: iconCenterY - 72, width: 144, height: 144)
        let rpath = CGPath(roundedRect: rect, cornerWidth: 28, cornerHeight: 28, transform: nil)
        ctx.saveGState()
        ctx.addPath(rpath)
        ctx.setFillColor(CGColor(colorSpace: colorSpace, components: [0.18, 0.145, 0.275, 0.42])!)
        ctx.fillPath()
        ctx.addPath(rpath)
        ctx.setStrokeColor(CGColor(colorSpace: colorSpace, components: [0.68, 0.60, 0.90, 0.22])!)
        ctx.setLineWidth(1.25)
        ctx.strokePath()
        ctx.restoreGState()
    }

    // 6. Center modern glowing arrow pointing right (x=275..365, y=iconCenterY)
    let arrowStartX: CGFloat = 282
    let arrowEndX: CGFloat = 358
    let arrowY = iconCenterY

    // Soft glow behind arrow
    let arrowGlowColors = [
        CGColor(colorSpace: colorSpace, components: [0.75, 0.64, 0.96, 0.26])!,
        CGColor(colorSpace: colorSpace, components: [0.75, 0.64, 0.96, 0.0])!,
    ] as CFArray
    if let ag = CGGradient(colorsSpace: colorSpace, colors: arrowGlowColors, locations: [0.0, 1.0]) {
        ctx.drawRadialGradient(
            ag,
            startCenter: CGPoint(x: 320, y: arrowY),
            startRadius: 0,
            endCenter: CGPoint(x: 320, y: arrowY),
            endRadius: 56,
            options: [.drawsBeforeStartLocation]
        )
    }

    let arrowPath = CGMutablePath()
    // Shaft
    arrowPath.move(to: CGPoint(x: arrowStartX, y: arrowY))
    arrowPath.addLine(to: CGPoint(x: arrowEndX - 6, y: arrowY))
    // Arrowhead
    arrowPath.move(to: CGPoint(x: arrowEndX - 22, y: arrowY + 16))
    arrowPath.addLine(to: CGPoint(x: arrowEndX, y: arrowY))
    arrowPath.addLine(to: CGPoint(x: arrowEndX - 22, y: arrowY - 16))

    ctx.saveGState()
    ctx.addPath(arrowPath)
    ctx.setLineWidth(5.5)
    ctx.setLineCap(.round)
    ctx.setLineJoin(.round)
    ctx.replacePathWithStrokedPath()
    ctx.clip()
    let arrowColors = [
        CGColor(colorSpace: colorSpace, components: [0.73, 0.65, 0.97, 1.0])!, // #BAA6F7 lavender
        CGColor(colorSpace: colorSpace, components: [0.90, 0.67, 0.79, 1.0])!, // #E6ABC9 rose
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

    // 7. English header text at top ("Install Lumix" + "Drag Lumix to Applications to install")
    let titleStyle = NSMutableParagraphStyle()
    titleStyle.alignment = .center

    let titleAttrs: [NSAttributedString.Key: Any] = [
        .font: NSFont.systemFont(ofSize: 28, weight: .bold),
        .foregroundColor: NSColor(calibratedRed: 0.97, green: 0.96, blue: 1.0, alpha: 1.0),
        .paragraphStyle: titleStyle,
    ]
    let subtitleAttrs: [NSAttributedString.Key: Any] = [
        .font: NSFont.systemFont(ofSize: 13.5, weight: .medium),
        .foregroundColor: NSColor(calibratedRed: 0.78, green: 0.75, blue: 0.88, alpha: 0.92),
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
