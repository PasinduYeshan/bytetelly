// Renders the Android TV launcher banner (320x180 dp, written at xhdpi = 640x360 px).
// Usage: swift scripts/render-banner.swift android/app/src/main/res/drawable-xhdpi/banner.png
import AppKit

let out = CommandLine.arguments.count > 1 ? CommandLine.arguments[1] : "banner.png"
let w = 640, h = 360
let rep = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: w, pixelsHigh: h, bitsPerSample: 8,
                           samplesPerPixel: 4, hasAlpha: true, isPlanar: false,
                           colorSpaceName: .deviceRGB, bytesPerRow: 0, bitsPerPixel: 0)!
NSGraphicsContext.saveGraphicsState()
NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: rep)
let ctx = NSGraphicsContext.current!.cgContext
// Flip to top-left origin so coordinates match the icon's vector path.
ctx.translateBy(x: 0, y: CGFloat(h)); ctx.scaleBy(x: 1, y: -1)

func color(_ hex: UInt32) -> NSColor {
    NSColor(srgbRed: CGFloat((hex >> 16) & 0xFF) / 255, green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255, alpha: 1)
}
color(0x0D1117).setFill(); NSRect(x: 0, y: 0, width: w, height: h).fill()

// Icon artwork (same geometry as ic_launcher_foreground, 108-unit viewport) scaled and placed left.
let s: CGFloat = 3.0, ox: CGFloat = 8, oy: CGFloat = 18
func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: ox + x * s, y: oy + y * s) }
ctx.setLineCap(.round); ctx.setLineJoin(.round); ctx.setLineWidth(4 * s)
ctx.setStrokeColor(color(0xE6EDF3).cgColor)
ctx.addPath(CGPath(roundedRect: CGRect(origin: p(26, 36), size: CGSize(width: 56 * s, height: 34 * s)),
                   cornerWidth: 4 * s, cornerHeight: 4 * s, transform: nil))
ctx.strokePath()
ctx.move(to: p(44, 78)); ctx.addLine(to: p(64, 78)); ctx.strokePath()
ctx.setStrokeColor(color(0x4FC3F7).cgColor)
let pts: [(CGFloat, CGFloat)] = [(33, 60), (42, 60), (47, 48), (54, 63), (60, 44), (66, 56), (75, 56)]
ctx.move(to: p(pts[0].0, pts[0].1)); for q in pts.dropFirst() { ctx.addLine(to: p(q.0, q.1)) }
ctx.strokePath()

// Text is drawn unflipped.
ctx.scaleBy(x: 1, y: -1); ctx.translateBy(x: 0, y: -CGFloat(h))
let title = NSAttributedString(string: "ByteTelly", attributes: [
    .font: NSFont.systemFont(ofSize: 76, weight: .bold), .foregroundColor: color(0xE6EDF3)])
title.draw(at: NSPoint(x: 300, y: 168))
let tag = NSAttributedString(string: "Know every byte your TV uses", attributes: [
    .font: NSFont.systemFont(ofSize: 22, weight: .medium), .foregroundColor: color(0x9DA7B3)])
tag.draw(at: NSPoint(x: 304, y: 128))
NSGraphicsContext.restoreGraphicsState()
try! rep.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: out))
print("wrote \(out)")
