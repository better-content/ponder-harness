import groovy.json.JsonSlurper
import java.awt.Color
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

tasks.register("compareBeat") {
    description = "Compare the same rendered tick in two completed runs."
    mustRunAfter("runClient")
    doLast {
        val tick = project.property("tick").toString().toInt()
        val dirs = listOf("before", "after").map { file(project.property(it).toString()) }
        val runs = dirs.map { JsonSlurper().parse(it.resolve("result.json")) as Map<*, *> }
        for (key in listOf("item", "scene", "width", "height", "guiScale"))
            require(runs[0][key] == runs[1][key]) { "Cannot compare: $key differs" }
        val frames = dirs.zip(runs).map { (dir, run) ->
            require(tick in run["ticks"] as List<*>) { "Missing tick $tick in $dir" }
            requireNotNull(ImageIO.read(dir.resolve("tick-$tick.png"))).also {
                require(it.width == run["width"] && it.height == run["height"])
            }
        }
        val (width, height) = frames.first().let { it.width to it.height }
        val result = BufferedImage(width * 2, height + 24, BufferedImage.TYPE_INT_RGB)
        val g = result.createGraphics()
        try {
            frames.forEachIndexed { i, frame ->
                g.drawImage(frame, i * width, 0, null)
                g.color = Color.WHITE
                g.drawString("${listOf("Before", "After")[i]}: ${runs[i]["scene"]} — tick $tick", i * width + 6, height + 17)
            }
        } finally { g.dispose() }
        val output = dirs.last().resolve("compare-$tick.png")
        check(ImageIO.write(result, "png", output))
        println(output)
    }
}
