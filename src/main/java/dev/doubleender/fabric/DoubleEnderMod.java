package dev.doubleender.fabric;

import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Hybrid double ender chest.
 *   slots 0-26  = the player's normal vanilla ender chest (so removing the mod loses nothing)
 *   slots 27-53 = extra slots, saved on the player as a persistent attachment
 * Server-side only: the client just sees a normal 6-row chest GUI.
 */
public class DoubleEnderMod implements ModInitializer {
    public static final String MOD_ID = "doubleender";
    private static final int EXTRA_SLOTS = 27;

    /** Extra 27 slots, stored in the player's data. copyOnDeath = items survive death, like a real ender chest. */
    public static final AttachmentType<List<ItemStack>> EXTRA = AttachmentRegistry.<List<ItemStack>>create(
            Identifier.fromNamespaceAndPath(MOD_ID, "extra_slots"),
            builder -> builder
                    .persistent(Codec.list(ItemStack.OPTIONAL_CODEC))
                    .copyOnDeath());

    @Override
    public void onInitialize() {
        UseBlockCallback.EVENT.register(DoubleEnderMod::onUseBlock);
    }

    private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) return InteractionResult.PASS;

        BlockPos pos = hit.getBlockPos();
        if (!level.getBlockState(pos).is(Blocks.ENDER_CHEST)) return InteractionResult.PASS;

        // Vanilla behaviour: sneaking with an item in hand places blocks instead of opening.
        if (player.isShiftKeyDown() && !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;

        // Vanilla behaviour: a solid block on top stops the chest from opening.
        BlockPos above = pos.above();
        if (level.getBlockState(above).isRedstoneConductor(level, above)) return InteractionResult.PASS;

        // Client side: just swallow the click, the server opens the GUI.
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;

        // Same as vanilla: lets the lid animate and keeps the GUI tied to this chest.
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof EnderChestBlockEntity chest) {
            sp.getEnderChestInventory().setActiveChest(chest);
        }

        SimpleContainer extra = loadExtra(sp);
        CompoundContainer combined = new CompoundContainer(sp.getEnderChestInventory(), extra);

        sp.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> ChestMenu.sixRows(id, inv, combined),
                Component.translatable("container.enderchest")));
        return InteractionResult.SUCCESS;
    }

    private static SimpleContainer loadExtra(ServerPlayer player) {
        SimpleContainer c = new SimpleContainer(EXTRA_SLOTS);
        List<ItemStack> saved = player.getAttached(EXTRA);
        if (saved != null) {
            for (int i = 0; i < Math.min(EXTRA_SLOTS, saved.size()); i++) {
                c.setItem(i, saved.get(i).copy());
            }
        }
        // Save to the player every time the extra half changes (no separate "on close" step to forget).
        c.addListener(changed -> saveExtra(player, c));
        return c;
    }

    private static void saveExtra(ServerPlayer player, SimpleContainer c) {
        List<ItemStack> out = new ArrayList<>(EXTRA_SLOTS);
        for (int i = 0; i < EXTRA_SLOTS; i++) out.add(c.getItem(i).copy());
        player.setAttached(EXTRA, out);
    }
}
