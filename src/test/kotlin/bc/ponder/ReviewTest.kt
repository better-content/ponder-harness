package bc.ponder

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

class ReviewTest {
    @Test fun beatsAreExactAndBounded() {
        assertEquals(listOf(2, 35), parseBeats("2, 35"))
        for (bad in listOf("", "2,1", "2,2", "0", "72001", "1..8", (1..65).joinToString(","))) {
            assertThrows(IllegalArgumentException::class.java) { parseBeats(bad) }
        }
    }
    @Test fun sheetUsesTheRequestedFramesInOrder(@TempDir dir: File) {
        val ticks = listOf(2, 9)
        ticks.forEach { tick ->
            val image = BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB)
            for (x in 0..1) for (y in 0..1) image.setRGB(x,y,tick shl 16)
            ImageIO.write(image, "png", dir.resolve("tick-$tick.png"))
        }
        contactSheet(dir, ticks, "demo")
        val sheet = ImageIO.read(dir.resolve("sheet.png"))
        assertEquals(800, sheet.width)
        ticks.forEachIndexed { i, tick -> assertEquals(tick, (sheet.getRGB(i * 400 + 10, 10) ushr 16) and 255) }
    }
}
