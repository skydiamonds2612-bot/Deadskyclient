package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.ChatModule;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Chat+: Zeitstempel und Buendeln. Greift nur, wenn die Methode in der Version genau so heisst, sonst passiert nichts. */
@Mixin(ChatComponent.class)
public abstract class ChatMixin {
    @Shadow
    @Final
    private List<?> allMessages;

    @Shadow
    private void refreshTrimmedMessages() {
    }

    @ModifyVariable(method = {"addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V"}, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private Component deadsky$chat(Component in) {
        if (!ChatModule.active()) {
            return in;
        }
        Component out = in;
        if (ChatModule.wantSpam()) {
            int n = ChatModule.repeat(in.getString());
            if (n > 1 && !allMessages.isEmpty()) {
                allMessages.remove(0);
                refreshTrimmedMessages();
                out = Component.empty().append(in).append(Component.literal(" (x" + n + ")").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }
        if (ChatModule.wantStamp()) {
            out = Component.empty().append(Component.literal(ChatModule.stampText()).withStyle(net.minecraft.ChatFormatting.GRAY)).append(out);
        }
        return out;
    }
}
