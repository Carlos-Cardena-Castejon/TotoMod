package com.toto.entity;

import com.toto.action.TotoActionExecutor;
import com.toto.ai.TotoActionType;
import com.toto.ai.TotoDecisionTree;
import com.toto.ai.TotoMLP;
import com.toto.ai.TotoMemory;
import com.toto.ai.TotoState;
import com.toto.persistence.TotoPersistence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Locale;

public class TotoEntity extends PathfinderMob {
    private final TotoState state;
    private final TotoMemory memory;
    private final TotoMLP mlp;
    private double[] lastPerception = new double[TotoMLP.INPUT_SIZE];

    public TotoEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.state = new TotoState();
        this.memory = new TotoMemory();
        this.mlp = new TotoMLP();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            if (this.tickCount % 20 == 0) {
                updatePhysiology();
                TotoDecisionTree.DecisionResult decision = TotoDecisionTree.decide(this, this.mlp);
                this.lastPerception = decision.perception();
                double reward = TotoActionExecutor.execute(this, decision.action());
                this.mlp.train(decision.action(), reward);
                updateOverheadLabel(decision.action());
            }
        }
    }

    private void updatePhysiology() {
        state.ajustarHambre(0.25D);
        if (this.getNavigation().isInProgress()) {
            state.ajustarEnergia(-0.40D);
        } else {
            state.ajustarEnergia(0.30D);
        }

        if (state.getEnojo() > 0.0D) {
            state.ajustarEnojo(-0.50D);
        }

        Player nearest = this.level().getNearestPlayer(this, 6.0D);
        if (nearest != null && state.getEnojo() < 40.0D) {
            memory.recordInteraction(
                    nearest.getUUID(),
                    TotoMemory.InteractionType.ACCOMPANIED,
                    this.level().getGameTime(),
                    state
            );
        }
    }

    private void updateOverheadLabel(TotoActionType currentAction) {
        String label = String.format(
                Locale.ROOT,
                "Toto | H:%.0f E:%.0f En:%.0f C:%.0f [%s]",
                state.getHambre(),
                state.getEnergia(),
                state.getEnojo(),
                state.getConfianza(),
                currentAction.name()
        );
        this.setCustomName(Component.literal(label));
        this.setCustomNameVisible(true);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEdible()) {
            if (!this.level().isClientSide) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                this.heal(4.0F);
                memory.recordInteraction(
                        player.getUUID(),
                        TotoMemory.InteractionType.FED,
                        this.level().getGameTime(),
                        state
                );
                this.mlp.train(TotoActionType.SEEK_FOOD, 1.0D);
                updateOverheadLabel(TotoActionType.SEEK_FOOD);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean damaged = super.hurt(source, amount);
        if (damaged && !this.level().isClientSide && source.getEntity() instanceof Player attacker) {
            memory.recordInteraction(
                    attacker.getUUID(),
                    TotoMemory.InteractionType.HURT,
                    this.level().getGameTime(),
                    state
            );
            this.mlp.train(TotoActionType.FOLLOW, -0.8D);
        }
        return damaged;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        TotoPersistence.save(tag, this.state, this.memory, this.mlp);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        TotoPersistence.load(tag, this.state, this.memory, this.mlp);
    }

    public TotoState getTotoState() {
        return state;
    }

    public TotoMemory getTotoMemory() {
        return memory;
    }

    public TotoMLP getMlp() {
        return mlp;
    }

    public double[] getLastPerception() {
        return lastPerception;
    }
}