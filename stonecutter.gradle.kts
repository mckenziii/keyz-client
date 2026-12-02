plugins {
    id("dev.kikugie.stonecutter")
}

// The version the code is currently switched to (Stonecutter rewrites the //? comments when this changes)
stonecutter active "1.21.11"

// Version-specific code is marked in the source with //? if <condition> { ... //?} comments.
// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    // BseFndr (Base Finding + Donut panels) is bundled only where a BseFndr build exists
    constants["bsefndr"] = current.version == "1.21.11"

    replacements {
        // 1.21.2 renamed the server's "carried item" packet
        string(current.parsed >= "1.21.2") {
            replace("ClientboundSetCarriedItemPacket", "ClientboundSetHeldSlotPacket")
        }
        // 1.20.2 moved the packets shared with the configuration phase to protocol.common
        string(current.parsed >= "1.20.2") {
            replace("protocol.game.ServerboundKeepAlivePacket", "protocol.common.ServerboundKeepAlivePacket")
        }
        // enchantments renamed in 1.20.5
        string(current.parsed >= "1.20.5") {
            replace("Enchantments.BLOCK_EFFICIENCY", "Enchantments.EFFICIENCY")
            replace("Enchantments.ALL_DAMAGE_PROTECTION", "Enchantments.PROTECTION")
        }
        // 1.21 rewrote vertex building: finished buffers are MeshData (BufferBuilder.RenderedBuffer before)
        string(current.parsed >= "1.21") {
            replace("BufferBuilder.RenderedBuffer", "MeshData")
            replace("gui.screens.OptionsScreen;", "gui.screens.options.OptionsScreen;")
        }
        // Minecraft.getTimer() became getDeltaTracker() in 1.21.2
        string(current.parsed >= "1.21.2") {
            replace(".getTimer()", ".getDeltaTracker()")
        }
        // GlStateManager moved to blaze3d.opengl in 1.21.5
        string(current.parsed >= "1.21.5") {
            replace("blaze3d.platform.GlStateManager", "blaze3d.opengl.GlStateManager")
        }
        // Mojang renamed ResourceLocation to Identifier in 1.21.11
        string(current.parsed >= "1.21.11") {
            replace("ResourceLocation", "Identifier")
            // classes Mojang moved into new packages in 1.21.11
            replace("import net.minecraft.Util;", "import net.minecraft.util.Util;")
            replace("entity.vehicle.Boat;", "entity.vehicle.boat.Boat;")
            replace("entity.projectile.ThrownEnderpearl;", "entity.projectile.throwableitemprojectile.ThrownEnderpearl;")
            replace("entity.projectile.Arrow;", "entity.projectile.arrow.Arrow;")
        }
        // 26.1: GUI drawing became render-state extraction, and inventory clicks are "container input"
        string(current.parsed >= "26.1") {
            replace("GuiGraphics", "GuiGraphicsExtractor")
            replace("ClickType", "ContainerInput")
            replace("handleInventoryMouseClick", "handleContainerInput")
            replace("renderer.state.CameraRenderState", "renderer.state.level.CameraRenderState")
            replace("renderer/state/CameraRenderState", "renderer/state/level/CameraRenderState")
        }
        // 26.2 moved the slimes (and magma cubes) into their own package, the screen and HUD into Minecraft.gui
        // (Gui owns the screen, Gui.hud is the in-game HUD), the main render target and camera into GameRenderer,
        // and the entity type constants into EntityTypes (files using them import it for 26.2+).
        // Every Minecraft instance here is called mc (or Minecraft.getInstance()); keep it that way for these rules.
        string(current.parsed >= "26.2") {
            replace("entity.monster.Slime;", "entity.monster.cubemob.Slime;")
            replace("mc.screen", "mc.gui.screen()")
            replace(".setScreen(", ".gui.setScreen(")
            replace("mc.getOverlay()", "mc.gui.overlay()")
            replace("mc.gui.getChat()", "mc.gui.hud.getChat()")
            replace("options.hideGui", "gui.hud.isHidden()")
            replace("getMainRenderTarget()", "gameRenderer.mainRenderTarget()")
            replace("gameRenderer.getMainCamera()", "gameRenderer.mainCamera()")
            replace("gui.Gui.getMobEffectSprite", "gui.Hud.getMobEffectSprite")
            replace("EntityType.", "EntityTypes.")
        }
        // 26.3 moved the GPU API out of blaze3d into com.mojang.renderpearl and replaced GLFW with SDL3
        // (KeYZ's GLFW constants then come from free.minced.compat.GLFW, see Keys)
        string(current.parsed >= "26.3") {
            replace("org.lwjgl.glfw.GLFW", "free.minced.compat.GLFW")
            replace("com.mojang.blaze3d.opengl.GlTexture", "com.mojang.renderpearl.backend.opengl.GlTexture")
            replace("com.mojang.blaze3d.vertex.VertexFormat", "com.mojang.renderpearl.api.vertex.VertexFormat")
            replace("com.mojang.blaze3d.PrimitiveTopology", "com.mojang.renderpearl.api.pipeline.PrimitiveTopology")
            replace("com/mojang/blaze3d/buffers/GpuBufferSlice", "com/mojang/renderpearl/api/buffers/GpuBufferSlice")
            // PoseStack takes rotations as rotate(Quaternionfc) from 26.3 (mulPose is for matrices only)
            replace(".mulPose(Axis.", ".rotate(Axis.")
        }
    }
}
