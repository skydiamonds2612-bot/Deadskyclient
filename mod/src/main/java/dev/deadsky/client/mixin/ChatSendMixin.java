package dev.deadsky.client.mixin;

import dev.deadsky.client.module.impl.ChatModule;
import net.minecraft.client.gui.screen.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Chat+: Emojis und Kuerzel beim Abschicken. Zwei Varianten, je nach Version greift hoechstens eine. */
@Mixin(ChatScreen.class)
public abstract class ChatSendMixin {
    @ModifyVariable(method = "sendMessage(Ljava/lang/String;Z)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private String deadsky$out(String s) {
        return ChatModule.outgoing(s);
    }

    @ModifyVariable(method = "sendMessage(Ljava/lang/String;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private String deadsky$out2(String s) {
        return ChatModule.outgoing(s);
    }

    @ModifyVariable(method = "sendMessage(Ljava/lang/String;Z)Z", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private String deadsky$out3(String s) {
        return ChatModule.outgoing(s);
    }
}
