package dev.deadsky.client.module.impl;

import dev.deadsky.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.deadsky.client.gfx.Gfx;

/** Zeigt, wie viele Totems und Pfeile du hast, und wie viele Stueck des Items in deiner Hand. */
public class ItemHudModule extends Module {
    private static final int ROW = 18;

    public ItemHudModule() {
        super("Item-HUD", "Anzahl Totems, Pfeile und des Items in der Hand.", true);
    }

    @Override
    public boolean isHud() {
        return true;
    }

    @Override
    public int hudWidth(Minecraft mc) {
        return 20 + mc.font.width("x0000");
    }

    @Override
    public int hudHeight(Minecraft mc) {
        return 3 * ROW;
    }

    @Override
    protected int defaultX(int sw, int sh) {
        return sw - 100;
    }

    @Override
    protected int defaultY(int sw, int sh) {
        return sh / 2 + 20;
    }

    @Override
    public void renderHud(Gfx context, Minecraft mc, int x, int y) {
        Player p = mc.player;
        row(context, mc, x, y, new ItemStack(Items.TOTEM_OF_UNDYING),
                p == null ? 2 : count(p, Items.TOTEM_OF_UNDYING));
        row(context, mc, x, y + ROW, new ItemStack(Items.ARROW),
                p == null ? 64 : count(p, Items.ARROW) + count(p, Items.SPECTRAL_ARROW) + count(p, Items.TIPPED_ARROW));
        if (p == null) {
            row(context, mc, x, y + 2 * ROW, new ItemStack(Items.GOLDEN_APPLE), 12);
            return;
        }
        ItemStack held = p.getMainHandItem();
        if (!held.isEmpty()) {
            row(context, mc, x, y + 2 * ROW, held, count(p, held.getItem()));
        }
    }

    private static void row(Gfx context, Minecraft mc, int x, int y, ItemStack icon, int amount) {
        context.drawItem(icon, x, y);
        context.drawTextWithShadow(mc.font, "x" + amount, x + 20, y + 4, amount > 0 ? 0xFFFFFFFF : 0xFFFF5555);
    }

    /** Zaehlt alle Stuecke dieses Items im ganzen Inventar (Hotbar, Rucksack, Ruestung, Zweithand). */
    private static int count(Player player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }
}
