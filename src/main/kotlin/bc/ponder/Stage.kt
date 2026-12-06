package bc.ponder

import net.minecraft.nbt.NbtIo
import net.minecraft.nbt.Tag
import java.io.InputStream

/** X increases right; Z increases down on each horizontal slice. Numbers index the vanilla structure palette. */
fun stageMap(input: InputStream): String {
    val root = NbtIo.readCompressed(input)
    val size = root.getList("size", Tag.TAG_INT.toInt())
    val (w,h,d) = (0..2).map(size::getInt)
    require(size.size == 3 && listOf(w,h,d).all { it in 1..256 } && w*h*d <= 1000000) { "Unsupported schematic size $size" }
    val cells = IntArray(w*h*d) { -1 }
    val palette = if (root.contains("palette")) root.getList("palette", 10) else root.getList("palettes", 9).getList(0)
    for (block in root.getList("blocks", 10)) {
        val tag = block as net.minecraft.nbt.CompoundTag
        val pos = tag.getList("pos", 3)
        val (x,y,z) = (0..2).map(pos::getInt)
        val state = tag.getInt("state")
        require(x in 0 until w && y in 0 until h && z in 0 until d && state in palette.indices)
        cells[(y*d+z)*w+x] = state
    }
    fun cell(x: Int, y: Int, z: Int) = cells[(y*d+z)*w+x]
    val air = palette.indices.filter { palette.getCompound(it).getString("Name") in setOf("minecraft:air", "minecraft:cave_air", "minecraft:void_air") }.toSet() + -1
    fun symbol(state: Int?) = if (state == null || state < 0) "." else state.toString()
    return buildString {
        appendLine("Size X/Y/Z: $w/$h/$d. First palette; '.' = absent. Schematic before storyboard edits.")
        palette.forEachIndexed { i, tag -> appendLine("$i = $tag") }
        appendLine("Top view (looking down -Y): columns X, rows Z; nearest non-air palette index")
        for (z in 0 until d) appendLine("Z=$z: " + (0 until w).joinToString(" ") { x ->
            symbol((h-1 downTo 0).map { y -> cell(x,y,z) }.firstOrNull { it !in air })
        })
        appendLine("Front view (looking along +Z): columns X, rows Y")
        for (y in h-1 downTo 0) appendLine("Y=$y: " + (0 until w).joinToString(" ") { x ->
            symbol((0 until d).map { z -> cell(x,y,z) }.firstOrNull { it !in air })
        })
        for (y in 0 until h) {
            appendLine("Y=$y  columns: X=0..${w-1}")
            for (z in 0 until d) {
                append("Z=$z:")
                for (x in 0 until w) append(" " + symbol(cell(x,y,z)))
                appendLine()
            }
        }
    }
}
