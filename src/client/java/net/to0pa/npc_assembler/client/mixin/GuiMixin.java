package net.to0pa.npc_assembler.client.mixin;

import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.to0pa.npc_assembler.client.impl.WandModeBar;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The held-item name popup above the hotbar overlaps the wand's mode bar, so it is skipped while the bar is shown.
@ApiStatus.Internal
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(Gui.class)
public abstract class GuiMixin {

    //? if fabric {
    @Inject(method = "renderSelectedItemName", at = @At("HEAD"), cancellable = true)
    private void npc_assembler$hideItemNameBehindWandModeBar(GuiGraphics guiGraphics, CallbackInfo ci) {
        if (WandModeBar.isOpen(Minecraft.getInstance())) ci.cancel();
    }
    //?} else {
    /*@Inject(method = "renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;I)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void npc_assembler$hideItemNameBehindWandModeBar(GuiGraphics guiGraphics, int yShift, CallbackInfo ci) {
        if (WandModeBar.isOpen(Minecraft.getInstance())) ci.cancel();
    }
    *///?}
}
