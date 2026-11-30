package free.minced.framework.render2.shader;

import free.minced.framework.render2.glyph.TtfGlyphPipeline;
import free.minced.framework.render2.pipeline.BlurPipeline;
import free.minced.framework.render2.pipeline.OutlinePipeline;
import free.minced.framework.render2.pipeline.RectPipeline;
import free.minced.framework.render2.pipeline.TexturePipeline;

public class RenderCore {
    private final RectPipeline rectPipeline = new RectPipeline();
    private final OutlinePipeline outlinePipeline = new OutlinePipeline();
    private final TexturePipeline texturePipeline = new TexturePipeline();
    private final BlurPipeline blurPipeline = new BlurPipeline();
    private final TtfGlyphPipeline ttfGlyphPipeline = new TtfGlyphPipeline();

    public RectPipeline getRectPipeline() { return rectPipeline; }
    public OutlinePipeline getOutlinePipeline() { return outlinePipeline; }
    public TexturePipeline getTexturePipeline() { return texturePipeline; }
    public BlurPipeline getBlurPipeline() { return blurPipeline; }
    public TtfGlyphPipeline getTtfGlyphPipeline() { return ttfGlyphPipeline; }

    public void close() {
        rectPipeline.close();
        outlinePipeline.close();
        texturePipeline.close();
        blurPipeline.close();
        ttfGlyphPipeline.close();
    }
}
