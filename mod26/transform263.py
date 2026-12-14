"""Passt den 26.1-Quelltext (mod26) fuer Minecraft ab 26.3 an (laeuft nur im CI vor dem Build).

26.3: Bildschirm/Toasts liegen in `Minecraft.gui`, Tasten-Konstanten in InputConstants (kein GLFW mehr),
InputConstants.Type.KEYSYM heisst KEYBOARD, publishServer nimmt einen MultiplayerScope."""
import pathlib
import re
import sys

root = pathlib.Path(sys.argv[1])
OLD = "--v262" in sys.argv  # 26.2: Bildschirm in Minecraft.gui, aber KEYSYM/publishServer wie in 26.1
KEYS = {"RIGHT_SHIFT": "RSHIFT", "LEFT_SHIFT": "LSHIFT"}
for f in root.rglob("*.java"):
    s = f.read_text(encoding="utf-8")
    o = s
    s = s.replace("import org.lwjgl.glfw.GLFW;", "import com.mojang.blaze3d.platform.InputConstants;")
    s = re.sub(r"GLFW\.GLFW_KEY_([A-Z_]+)", lambda m: "InputConstants.KEY_" + KEYS.get(m.group(1), m.group(1)), s)
    s = re.sub(r"(Minecraft\.getInstance\(\)|(?<![.\w])mc|(?<![.\w])client)\.setScreen\(", r"\1.gui.setScreen(", s)
    s = re.sub(r"(?<![.\w])(mc|client)\.screen\b(?!\()", r"\1.gui.screen()", s)
    s = s.replace("mc.getToastManager()", "mc.gui.toastManager()")
    if not OLD:
        s = s.replace("InputConstants.Type.KEYSYM", "InputConstants.Type.KEYBOARD")
    if not OLD:
        s = s.replace("InputConstants.isKeyDown(mc.getWindow(), code)", "InputConstants.isKeyDown(code)")
    if OLD:
        s = s.replace("server.publishServer(mc.gameMode.getPlayerMode(), false,", "server.publishServer(net.minecraft.server.MinecraftServer.MultiplayerScope.LAN, mc.gameMode.getPlayerMode(), false,")
    else:
        s = s.replace("server.publishServer(mc.gameMode.getPlayerMode(), false,", "server.publishServer(net.minecraft.server.MinecraftServer.MultiplayerScope.LAN, false,")
    s = s.replace("mc.options.hideGui", "mc.gui.hud.isHidden()")
    s = s.replace("Util.getPlatform().openFile(", "dev.deadsky.client.util.Compat26.openFile(")
    s = s.replace("mc.gui.setOverlayMessage(", "dev.deadsky.client.util.Compat26.overlay(mc, ")
    s = s.replace("input.scancode()", "0")
    if s != o:
        f.write_text(s, encoding="utf-8")
        print("angepasst:", f.name)
