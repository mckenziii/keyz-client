package free.minced.framework.font;

@com.github.bsideup.jabel.Desugar

record Glyph(int u, int v, int width, int height, char value, GlyphMap owner) {
}