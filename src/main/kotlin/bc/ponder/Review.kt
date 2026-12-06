package bc.ponder

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

fun parseBeats(input: String): List<Int> {
    val ticks = input.split(',').map { it.trim().toInt() }
    require(ticks.size <= 64 && ticks.all { it in 1..72000 } && ticks.zipWithNext().all { (a,b) -> a < b }) {
        "Specify 1–64 strictly increasing scene ticks in 1..72000"
    }
    return ticks
}

fun contactSheet(dir: File, ticks: List<Int>, title: String) {
    val width = 400
    val height = 225
    val cols = minOf(3, ticks.size)
    val sheet = BufferedImage(cols * width, ((ticks.size + cols - 1) / cols) * (height + 24), BufferedImage.TYPE_INT_RGB)
    val g = sheet.createGraphics()
    try {
        ticks.forEachIndexed { i, tick ->
            val frame = requireNotNull(ImageIO.read(dir.resolve("tick-$tick.png")))
            val x = i % cols * width
            val y = i / cols * (height + 24)
            val scale = minOf(width.toDouble() / frame.width, height.toDouble() / frame.height)
            g.drawImage(frame, x, y, (scale * frame.width).toInt(), (scale * frame.height).toInt(), null)
            g.color = Color.WHITE
            g.drawString("$title  |  tick $tick", x + 4, y + height + 16)
        }
    } finally { g.dispose() }
    check(ImageIO.write(sheet, "png", dir.resolve("sheet.png")))
}
