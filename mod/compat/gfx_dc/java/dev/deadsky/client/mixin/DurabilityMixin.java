package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.DurabilityNumbersModule;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Haltbarkeits-Zahlen an Items (Inventar und Hotbar). */
@Mixin(DrawContext.class)
public class DurabilityMixin {
    @Inject(method = "drawStackOverlay(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/item/ItemStack;IILjava/lang/String;)V", at = @At("RETURN"), require = 0)
    private void deadsky$dur(TextRenderer font, ItemStack stack, int x, int y, String countOverride, CallbackInfo ci) {
        if (!DurabilityNumbersModule.active() || stack.isEmpty() || !stack.isDamageable()) {
            return;
        }
        int max = stack.getMaxDamage();
        int left = max - stack.getDamage();
        String t = DurabilityNumbersModule.text(left, max);
        DrawContext self = (DrawContext) (Object) this;
        self.drawText(font, t, x + 17 - font.getWidth(t), y + 9, DurabilityNumbersModule.color(left, max), true);
    }

    @Inject(method = "drawItemInSlot(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/item/ItemStack;IILjava/lang/String;)V", at = @At("RETURN"), require = 0)
    private void deadsky$dur2(TextRenderer font, ItemStack stack, int x, int y, String countOverride, CallbackInfo ci) {
        if (!DurabilityNumbersModule.active() || stack.isEmpty() || !stack.isDamageable()) {
            return;
        }
        int max = stack.getMaxDamage();
        int left = max - stack.getDamage();
        String t = DurabilityNumbersModule.text(left, max);
        DrawContext self = (DrawContext) (Object) this;
        self.drawText(font, t, x + 17 - font.getWidth(t), y + 9, DurabilityNumbersModule.color(left, max), true);
    }
}
