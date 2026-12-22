package autofish;

import autofish.mixin.FishingHookAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

public class AutoFish implements ClientModInitializer {
    private static final int RECAST_TICKS = 20; // 20 ticks = 1 second
    private int recastTimer = 0;
    private boolean enabled = false;
    private final RareCatch rareCatch = new RareCatch();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
            dispatcher.register(ClientCommands.literal("autofish").executes(command -> {
                enabled = !enabled;
                recastTimer = 0;
                command.getSource().sendFeedback(
                        Component.literal("Auto Fish " + (enabled ? "ON" : "OFF")));
                return 1;
            })));
    }

    private void tick(Minecraft client) {
        rareCatch.tick(client); // runs even when auto fishing is off

        if (!enabled || client.player == null || client.gameMode == null) {
            recastTimer = 0;
            return;
        }

        InteractionHand hand;
        if (client.player.getMainHandItem().is(Items.FISHING_ROD)) {
            hand = InteractionHand.MAIN_HAND;
        } else if (client.player.getOffhandItem().is(Items.FISHING_ROD)) {
            hand = InteractionHand.OFF_HAND;
        } else {
            recastTimer = 0; // put the rod away = pause
            return;
        }

        if (recastTimer > 0) {
            if (--recastTimer == 0 && client.player.fishing == null) {
                client.gameMode.useItem(client.player, hand); // cast
            }
        } else if (client.player.fishing != null
                && ((FishingHookAccessor) client.player.fishing).autofish$isBiting()) {
            client.gameMode.useItem(client.player, hand); // reel in
            recastTimer = RECAST_TICKS;
        }
    }
}
