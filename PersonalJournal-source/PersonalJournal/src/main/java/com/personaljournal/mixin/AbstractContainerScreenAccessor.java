package com.personaljournal.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read-only access to the inventory's top-left corner so the button can sit in the right place. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int personaljournal$getLeftPos();

    @Accessor("topPos")
    int personaljournal$getTopPos();
}
