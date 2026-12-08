package com.nationsmod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Verhindert Bauen und Abbauen in fremden Nationsgebieten (nur Overworld). */
@Mod.EventBusSubscriber(modid = NationsMod.MODID)
public class ClaimProtection {

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (isBlocked(event.getLevel(), event.getPlayer(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player && isBlocked(event.getLevel(), player, event.getPos())) {
            event.setCanceled(true);
        }
    }

    private static boolean isBlocked(LevelAccessor level, Player player, BlockPos pos) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return false;
        if (sl.dimension() != net.minecraft.world.level.Level.OVERWORLD) return false;
        if (sp.hasPermissions(2) && sp.isCreative()) return false; // Admins im Creative dürfen alles

        NationManager mgr = NationManager.get(sl.getServer());
        Nation owner = mgr.getClaimOwner(new ChunkPos(pos).toLong());
        if (owner == null || owner.members.contains(sp.getUUID())) return false;

        sp.displayClientMessage(Component.literal("§cDieses Gebiet gehört " + owner.name + "."), true);
        return true;
    }
}
