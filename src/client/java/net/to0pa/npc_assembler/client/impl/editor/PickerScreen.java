package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.to0pa.npc_assembler.client.api.EditorSkinScreen;
import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;

@ApiStatus.Internal
public abstract class PickerScreen<T> extends Screen implements EditorSkinScreen {
    protected final EditorScreen parent;
    protected final Consumer<T> onPick;

    protected PickerScreen(EditorScreen parent, Consumer<T> onPick, Component title) {
        super(title);
        this.parent = parent;
        this.onPick = onPick;
    }

    protected void pick(T value) {
        minecraft.setScreen(parent);
        onPick.accept(value);
        parent.rebuildInspector();
    }

    protected abstract boolean scroll(double amount);

    //? if >=1.20.2 {
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return scroll(scrollY);
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return scroll(delta);
    }
    *///?}

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
