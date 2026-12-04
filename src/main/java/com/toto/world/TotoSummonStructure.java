package com.toto.world;

import com.toto.TotoMod;
import com.toto.entity.TotoEntity;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.block.state.pattern.BlockPatternBuilder;
import net.minecraft.world.level.block.state.predicate.BlockStatePredicate;

/**
 * Invocacion de Toto al estilo del golem: se construye una T invertida de lana
 * y la lana roja (la cabeza) se coloca al final.
 *
 *   ~ R ~     R = lana roja (cabeza, se coloca al ultimo)
 *   ~ P ~     P = lana rosa
 *   P P P
 *
 * Funciona en cualquier orientacion (de pie, acostada, girada), igual que el golem.
 */
public final class TotoSummonStructure {
    private TotoSummonStructure() {
    }

    private static final BlockPattern PATTERN = BlockPatternBuilder.start()
            .aisle("~R~", "~P~", "PPP")
            .where('R', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.RED_WOOL)))
            .where('P', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.PINK_WOOL)))
            .where('~', blockInWorld -> true)
            .build();

    // Celdas del patron que SI son lana (x, y). Las '~' no se tocan: pueden ser bloques de otra cosa.
    private static final int[][] WOOL_CELLS = {{1, 0}, {1, 1}, {0, 2}, {1, 2}, {2, 2}};

    /** Se llama una vez desde TotoMod.onInitialize(). */
    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClientSide || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            ItemStack held = player.getItemInHand(hand);
            if (!held.is(Items.RED_WOOL)) {
                return InteractionResult.PASS;
            }
            // Donde se va a colocar el bloque (cuenta bien si el clic fue sobre pasto alto, etc.)
            BlockPos placedPos = new BlockPlaceContext(player, hand, held, hitResult).getClickedPos();
            MinecraftServer server = world.getServer();
            if (server != null) {
                // Un tick despues, cuando el bloque ya se coloco
                server.execute(() -> {
                    if (world.getBlockState(placedPos).is(Blocks.RED_WOOL)) {
                        trySpawnToto(world, placedPos, player);
                    }
                });
            }
            return InteractionResult.PASS;
        });
    }

    public static boolean trySpawnToto(Level level, BlockPos placedPos, Player player) {
        if (level.isClientSide) {
            return false;
        }

        BlockPattern.BlockPatternMatch match = PATTERN.find(level, placedPos);
        if (match == null) {
            return false;
        }

        // Toto aparece en el centro de la base (x = 1, y = 2)
        BlockPos basePos = match.getBlock(1, 2, 0).getPos();
        TotoEntity toto = TotoMod.TOTO.create(level);
        if (toto == null) {
            return false;
        }

        // 1. Quitar solo la lana de la estructura, con particulas y sonido de ruptura
        for (int[] cell : WOOL_CELLS) {
            BlockInWorld blockInWorld = match.getBlock(cell[0], cell[1], 0);
            BlockPos pos = blockInWorld.getPos();
            level.levelEvent(2001, pos, Block.getId(blockInWorld.getState()));
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        // 2. Invocar a Toto. Nace SALVAJE: no se une al jugador ni gana confianza.
        //    Se domestica con su primera motish.
        float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
        toto.moveTo(basePos.getX() + 0.5D, basePos.getY() + 0.05D, basePos.getZ() + 0.5D, yaw, 0.0F);
        level.addFreshEntity(toto);

        if (player instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.SUMMONED_ENTITY.trigger(serverPlayer, toto);
        }

        // 3. Avisar a los bloques vecinos del cambio
        for (int[] cell : WOOL_CELLS) {
            level.blockUpdated(match.getBlock(cell[0], cell[1], 0).getPos(), Blocks.AIR);
        }
        return true;
    }
}
