package dev.deadsky.client.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;

/** Minecraft 1.21.11 hat keinen globalen Farbfilter mehr: Rainbow-GUI faerbt hier nur die DeadSky-Oberflaeche. */
@Mixin(Gui.class)
public class InGameHudMixin {
}
