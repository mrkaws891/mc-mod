package com.personaljournal;

import com.personaljournal.mixin.AbstractContainerScreenAccessor;
import com.personaljournal.mixin.ScreenInvoker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** Client-only entrypoint. No networking, no server component. */
public final class PersonalJournalClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        JournalStore.get(); // load notes early so the first open is instant

        // Re-runs every time the inventory is (re)built, e.g. when the recipe book is toggled,
        // so the button always follows the panel.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof InventoryScreen) {
                AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
                int x = pos.personaljournal$getLeftPos() + 78;
                int y = pos.personaljournal$getTopPos() + 5;
                ((ScreenInvoker) screen).personaljournal$addRenderableWidget(new JournalButton(x, y));
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> JournalStore.get().shutdown());
    }
}
