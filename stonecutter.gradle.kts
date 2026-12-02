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
    }
}
