package io.github.teunschuurmans.bettertogether.gametest.mixin;

import io.github.teunschuurmans.bettertogether.gametest.ChatRecorder;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Test-only: records every chat message and command that reaches the mock server, so tests can
 * prove the mod never sends one by itself. Records on the server thread only.
 */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
  @Inject(method = "handleChat", at = @At("HEAD"))
  private void bettertogether$recordChat(ServerboundChatPacket packet, CallbackInfo ci) {
    if (onServerThread()) {
      ChatRecorder.record(packet.message());
    }
  }

  @Inject(method = "handleChatCommand", at = @At("HEAD"))
  private void bettertogether$recordCommand(ServerboundChatCommandPacket packet, CallbackInfo ci) {
    if (onServerThread()) {
      ChatRecorder.record("/" + packet.command());
    }
  }

  @Inject(method = "handleSignedChatCommand", at = @At("HEAD"))
  private void bettertogether$recordSignedCommand(
      ServerboundChatCommandSignedPacket packet, CallbackInfo ci) {
    if (onServerThread()) {
      ChatRecorder.record("/" + packet.command());
    }
  }

  private boolean onServerThread() {
    return ((ServerGamePacketListenerImpl) (Object) this).player.level().getServer().isSameThread();
  }
}
