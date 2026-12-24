"""Zusaetzliche Anpassung fuer Minecraft 26.4 (nach transform263.py):
Screen.extractRenderState und die Fabric-Events bekommen Maus und Zeit nicht mehr als Parameter,
sondern aus dem GuiGraphicsExtractor (mouseX(), mouseY(), partialTicks()).
Ausserdem zaehlt MouseButtonInfo die Maustasten anders (links 1, Mitte 2, rechts 3), siehe btn() in DsScreen."""
import pathlib
import sys

root = pathlib.Path(sys.argv[1])
for f in root.rglob("*.java"):
    s = f.read_text(encoding="utf-8")
    o = s
    s = s.replace(
        "public final void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {\n        draw(new Gfx(context), mouseX, mouseY, delta);",
        "public final void extractRenderState(GuiGraphicsExtractor context) {\n        draw(new Gfx(context), context.mouseX(), context.mouseY(), context.partialTicks());")
    s = s.replace(
        "        diag(context, mouseX, mouseY);",
        "        diag(context, context.mouseX(), context.mouseY());")
    s = s.replace("super.extractRenderState(g.c, mouseX, mouseY, delta);", "super.extractRenderState(g.c);")
    s = s.replace("(context, tickCounter) -> ModuleManager.renderHud", "(context) -> ModuleManager.renderHud")
    s = s.replace("(scr, ctx, mx, my, d) -> {", "(scr, ctx) -> {\n            int mx = ctx.mouseX();\n            int my = ctx.mouseY();\n            float d = ctx.partialTicks();")
    s = s.replace("deadsky$render(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta, CallbackInfo ci)", "deadsky$render(GuiGraphicsExtractor ctx, CallbackInfo ci)")
    # Ab 26.4 zaehlt MouseButtonInfo die Tasten anders (links 1, Mitte 2, rechts 3): auf 0/1/2 zurueckrechnen
    s = s.replace(
        "private static int btn(MouseButtonEvent c) {\n        return c.button();",
        "private static int btn(MouseButtonEvent c) {\n        return c.isLeftMouse() ? 0 : c.isRightMouse() ? 1 : c.isMiddleMouse() ? 2 : c.button() + 10;")
    if s != o:
        f.write_text(s, encoding="utf-8")
        print("angepasst:", f.name)
