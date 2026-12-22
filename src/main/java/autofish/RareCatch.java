package autofish;

import autofish.mixin.FishingHookAccessor;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Plays the totem-style pop-up for rare catches, whether fishing manually or automatically. */
final class RareCatch {
    // 1% or rarer without Luck of the Sea. Delete lines here to change what counts.
    private static final Set<Item> RARE = Set.of(
            // treasure
            Items.BOW, Items.ENCHANTED_BOOK, Items.FISHING_ROD, Items.NAME_TAG,
            Items.NAUTILUS_SHELL, Items.SADDLE,
            // junk
            Items.BOWL, Items.LEATHER, Items.LEATHER_BOOTS, Items.ROTTEN_FLESH,
            Items.STICK, Items.STRING, Items.POTION, Items.BONE, Items.INK_SAC,
            Items.TRIPWIRE_HOOK);

    private static final SoundEvent CHIME = SoundEvent.createVariableRangeEvent(
            Identifier.fromNamespaceAndPath("autofish", "rare_catch"));

    private final Map<Item, Integer> totals = new HashMap<>(); // resets when the game closes
    private Vec3 bitePos;
    private int watchTicks = 0;

    void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            watchTicks = 0;
            return;
        }

        var hook = client.player.fishing;
        if (hook != null && ((FishingHookAccessor) hook).autofish$isBiting()) {
            bitePos = hook.position();
            watchTicks = 20;
            return;
        }

        if (watchTicks == 0) return;
        watchTicks--;
        if (hook != null) return; // not reeled in yet

        var caught = client.level.getEntitiesOfClass(ItemEntity.class,
                new AABB(bitePos, bitePos).inflate(4),
                item -> item.tickCount < 20 && !item.getItem().isEmpty());
        if (caught.isEmpty()) return;

        watchTicks = 0;
        var stack = caught.get(0).getItem();
        if (RARE.contains(stack.getItem())) {
            client.player.displayItemActivation(stack.copy());
            client.getSoundManager().play(
                    SimpleSoundInstance.forUI(CHIME, 1.0F));

            int total = totals.merge(stack.getItem(), stack.getCount(), Integer::sum);
            client.gui.hud.setOverlayMessage(Component.literal("Rare catch: ")
                    .append(stack.getHoverName())
                    .append(" x" + stack.getCount() + " (total: " + total + ")"), false);
        }
    }
}
