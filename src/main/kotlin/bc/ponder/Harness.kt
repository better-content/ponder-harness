package bc.ponder

import com.google.gson.GsonBuilder
import net.createmod.ponder.foundation.PonderIndex
import net.createmod.ponder.foundation.PonderScene
import net.createmod.ponder.foundation.ui.PonderUI
import net.minecraft.client.Minecraft
import net.minecraft.client.Screenshot
import net.minecraft.client.resources.language.I18n
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.Difficulty
import net.minecraft.world.level.*
import net.minecraft.world.level.levelgen.WorldOptions
import net.minecraft.world.level.levelgen.presets.WorldPresets
import net.minecraftforge.client.event.ScreenEvent
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.event.TickEvent
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID

@Mod("ponder_harness")
class Harness {
    init {
        FMLJavaModLoadingContext.get().modEventBus.addListener { event: FMLClientSetupEvent ->
            if (System.getProperty("ponderHarness.out") != null) event.enqueueWork(Runnable {
                PonderIndex.addPlugin(Demo)
                Capture.start()
            })
        }
    }
}

private class Preview(scene: PonderScene, var target: Int) : PonderUI(listOf(scene)) {
    // A software-rendered client can run several ticks between paints. Hold the
    // real UI on the requested scene tick until it has actually been rendered.
    override fun tick() { if (activeScene.currentTime < target) super.tick() }
}

private object Capture {
    val mc get() = Minecraft.getInstance()
    val item = ResourceLocation(System.getProperty("ponderHarness.item"))
    val id = ResourceLocation(System.getProperty("ponderHarness.scene"))
    val beats = parseBeats(System.getProperty("ponderHarness.ticks"))
    val dir = Path.of(System.getProperty("ponderHarness.out"))
    var world: String? = null
    var ui: Preview? = null
    var beat = 0
    var finished = false
    val evidence = linkedMapOf<String, Any>()

    fun start() {
        Files.createDirectories(dir.parent)
        Files.createDirectory(dir) // never mix with evidence from an older run
        MinecraftForge.EVENT_BUS.addListener(::tick)
        MinecraftForge.EVENT_BUS.addListener(::rendered)
    }

    fun tick(event: TickEvent.ClientTickEvent) {
        if (event.phase != TickEvent.Phase.END) return
        if (finished) { mc.stop(); return }
        if (world == null && mc.screen is TitleScreen && mc.overlay == null) {
            val name = "ponder-${UUID.randomUUID()}"
            world = name
            mc.options.guiScale().set(2)
            mc.resizeDisplay()
            val settings = LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, false, GameRules(), WorldDataConfiguration.DEFAULT)
            mc.createWorldOpenFlows().createFreshLevel(name, settings, WorldOptions(0L, false, false)) { registries ->
                registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions()
            }
        } else if (world != null && mc.player != null && mc.screen == null && mc.overlay == null && ui == null) {
            val entries = PonderIndex.getSceneAccess().registeredEntries.filter { it.key == item }.map { it.value }
            require(entries.isNotEmpty()) { "No Ponder registered for item $item" }
            val candidates = entries.flatMap { entry ->
                PonderIndex.getSceneAccess().compile(listOf(entry)).map { scene -> entry to scene }
            }
            val (entry, scene) = candidates.singleOrNull { it.second.id == id }
                ?: error("Expected one $id for $item. Available: ${candidates.map { it.second.id }}")
            val schematic = entry.schematicLocation
            val asset = ResourceLocation(schematic.namespace, "ponder/${schematic.path}.nbt")
            val resource = mc.resourceManager.getResource(asset).orElseThrow { IllegalStateException("Missing schematic: $asset") }
            resource.open().use { dir.resolve("stage.txt").toFile().writeText(stageMap(it)) }
            require(beats.last() <= scene.totalTime) { "Requested ${beats.last()}, scene ends at ${scene.totalTime}" }
            evidence.putAll(mapOf("scene" to id.toString(), "item" to item.toString(), "schematic" to asset.toString(), "pack" to resource.sourcePackId(), "title" to scene.title, "duration" to scene.totalTime, "guiScale" to mc.window.guiScale))
            val prefix = "${id.namespace}.ponder.${id.path}"
            evidence["languagePrefix"] = prefix
            evidence["localizedPanels"] = generateSequence(1) { it + 1 }.map { "$prefix.text_$it" }
                .takeWhile { I18n.exists(it) }.associateWith { I18n.get(it) }
            ui = Preview(scene, beats.first()).also(mc::setScreen)
        }
    }

    fun rendered(event: ScreenEvent.Render.Post) {
        val screen = ui ?: return
        if (event.screen !== screen || finished || mc.overlay != null) return
        val tick = screen.activeScene.currentTime
        if (tick != beats[beat]) return
        event.guiGraphics.flush()
        Screenshot.takeScreenshot(mc.mainRenderTarget).use { image ->
            image.writeToFile(dir.resolve("tick-$tick.png"))
            evidence["width"] = image.width
            evidence["height"] = image.height
        }
        beat++
        if (beat < beats.size) { screen.target = beats[beat]; return }
        contactSheet(dir.toFile(), beats, id.toString())
        evidence["ticks"] = beats
        dir.resolve("result.json").toFile().writeText(GsonBuilder().setPrettyPrinting().create().toJson(evidence))
        println("Ponder capture complete: $dir")
        finished = true
    }
}
