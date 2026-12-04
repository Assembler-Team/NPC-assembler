package net.to0pa.npc_assembler.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.Merchant;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Plays the trade sound when the trader is not an entity (vanilla casts to Entity right after the isClientSide check).
@ApiStatus.Internal
@Mixin(MerchantMenu.class)
public abstract class MerchantMenuMixin {
    @Shadow
    @Final
    private Merchant trader;

    @Definition(id = "trader", field = "Lnet/minecraft/world/inventory/MerchantMenu;trader:Lnet/minecraft/world/item/trading/Merchant;")
    @Definition(id = "isClientSide", method = "Lnet/minecraft/world/item/trading/Merchant;isClientSide()Z")
    @Expression("this.trader.isClientSide()")
    @ModifyExpressionValue(method = "playTradeSound", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean npc_assembler$skipNonEntityTrader(boolean clientSide) {
        // the branch casts the trader to Entity right after this check. Skip it for non-entity traders
        return clientSide || !(trader instanceof Entity);
    }

    @Inject(method = "playTradeSound", at = @At("RETURN"))
    private void npc_assembler$soundAtPlayer(CallbackInfo ci) {
        if (trader instanceof Entity || trader.isClientSide()) {
            return;
        }
        Player player = trader.getTradingPlayer();
        if (player != null) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    trader.getNotifyTradeSound(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }
}
