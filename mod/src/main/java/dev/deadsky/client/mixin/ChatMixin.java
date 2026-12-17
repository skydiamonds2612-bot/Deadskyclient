package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.ChatModule;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Chat+: Zeitstempel und Buendeln. Greift nur, wenn die Methode in der Version genau so heisst, sonst passiert nichts. */
@Mixin(ChatHud.class)
public abstract class ChatMixin {
    @Shadow
    @Final
    private List<?> messages;

    @Shadow
    private void refresh() {
    }

    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private Text deadsky$chat(Text in) {
        if (!ChatModule.active()) {
            return in;
        }
        Text out = in;
        if (ChatModule.wantSpam()) {
            int n = ChatModule.repeat(in.getString());
            if (n > 1 && !messages.isEmpty()) {
                messages.remove(0);
                refresh();
                out = Text.empty().append(in).append(Text.literal(" (x" + n + ")").formatted(net.minecraft.util.Formatting.GRAY));
            }
        }
        if (ChatModule.wantStamp()) {
            out = Text.empty().append(Text.literal(ChatModule.stampText()).formatted(net.minecraft.util.Formatting.GRAY)).append(out);
        }
        return out;
    }
}
