package bc.ponder

import net.createmod.ponder.api.registration.PonderPlugin
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper
import net.minecraft.resources.ResourceLocation

/** An editable storyboard, not a copy of Ponder's schematic. */
object Demo : PonderPlugin {
    override fun getModId() = "ponder_harness"
    override fun registerScenes(helper: PonderSceneRegistrationHelper<ResourceLocation>) {
        helper.addStoryBoard(ResourceLocation("minecraft:bricks"), ResourceLocation("ponder:debug/scene_1"), { scene, util ->
            scene.title("anchor", "Check a caption anchor")
            scene.configureBasePlate(0, 0, 5)
            scene.showBasePlate()
            scene.overlay().showText(36).text("Look at the front corner.").pointAt(util.vector().centerOf(0, 0, 4))
            scene.idle(40)
            scene.overlay().showText(36).text("Now inspect the back corner.").pointAt(util.vector().centerOf(4, 0, 4))
            scene.idle(40)
            scene.markAsFinished()
        })
    }
}
