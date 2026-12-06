package bc.ponder

import net.minecraft.nbt.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream

class StageTest {
    private fun ints(vararg n: Int) = ListTag().apply { n.forEach { add(IntTag.valueOf(it)) } }
    @Test fun reportsPaletteAndOrientedViews() {
        val structure = CompoundTag().apply {
            put("size", ints(2, 2, 2))
            put("palette", ListTag().apply { add(CompoundTag().apply { putString("Name", "minecraft:stone") }) })
            put("blocks", ListTag().apply { add(CompoundTag().apply { put("pos", ints(1, 1, 0)); putInt("state", 0) }) })
        }
        val bytes = ByteArrayOutputStream().also { NbtIo.writeCompressed(structure, it) }.toByteArray()
        val map = stageMap(bytes.inputStream())
        assertTrue(map.contains("minecraft:stone"))
        assertTrue(map.contains("Z=0: . 0\nZ=1: . ."))
        assertTrue(map.contains("Y=1: . 0\nY=0: . ."))
    }
}
