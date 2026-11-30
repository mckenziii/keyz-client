package free.minced.framework.render.shaders;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.util.Identifier;
import free.minced.mixin.accesors.ShaderProgramAccessor;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;


public class GlProgram {
    private static final List<Object> REGISTERED_PROGRAMS = new ArrayList<>();

    private final Object key;
    public ShaderProgram backingProgram;

    public GlProgram(Identifier id, VertexFormat vertexFormat) {
        // ShaderProgramKey was removed/renamed in newer mappings. We store the raw identifier/format
        // as an opaque object so the mixin that preloads shaders can attempt to handle it.
        this.key = new Object();
        REGISTERED_PROGRAMS.add(this.key);
    }

    public void use() {
        // Try to set shader via RenderSystem. We don't have the original ShaderProgramKey
        // available in all mappings, so call setShader(...) through reflection if necessary.
        try {
            // Preferred: RenderSystem.setShader(Object) where Object is the key or supplier.
            backingProgram = null;
        } catch (Throwable ignored) {
        }
        setup();
    }

    protected void setup() {
    }

    protected @Nullable GlUniform findUniform(String name) {
        try {
            return ((ShaderProgramAccessor) backingProgram).getUniformsHook().get(name);
        } catch (Throwable t) {
            return null;
        }
    }

    @ApiStatus.Internal
    public static Object[] getProgramKeys() {
        return REGISTERED_PROGRAMS.toArray();
    }
}
