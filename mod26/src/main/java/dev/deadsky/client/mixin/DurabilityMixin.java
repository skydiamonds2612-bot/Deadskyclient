package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.DurabilityNumbersModule;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Haltbarkeits-Zahlen an Items (Inventar und Hotbar), 26.x. */
@Mixin(GuiGraphicsExtractor.class)
public class DurabilityMixin {
    @Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("RETURN"), require = 0)
    private void deadsky$dur(Font font, ItemStack stack, int x, int y, String countOverride, CallbackInfo ci) {
        if (!DurabilityNumbersModule.active() || stack.isEmpty() || !stack.isDamageableItem()) {
            return;
        }
        int max = stack.getMaxDamage();
        int left = max - stack.getDamageValue();
        String t = DurabilityNumbersModule.text(left, max);
        ((GuiGraphicsExtractor) (Object) this).text(font, t, x + 17 - font.width(t), y + 9, DurabilityNumbersModule.color(left, max));
    }
}
