package com.toto.entity;

import com.toto.TotoMod;
import com.toto.action.TotoActionExecutor;
import com.toto.ai.TotoActionType;
import com.toto.ai.TotoDecisionTree;
import com.toto.ai.TotoMLP;
import com.toto.ai.TotoMemory;
import com.toto.ai.TotoState;
import com.toto.ai.TotoTuning;
import com.toto.persistence.TotoPersistence;
import com.toto.registry.ModItems;
import com.toto.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class TotoEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_MODE =
            SynchedEntityData.defineId(TotoEntity.class, EntityDataSerializers.INT);

    // Hinchado previo a la explosion (0 = normal). Se sincroniza para que el cliente lo dibuje.
    private static final EntityDataAccessor<Integer> DATA_SWELL =
            SynchedEntityData.defineId(TotoEntity.class, EntityDataSerializers.INT);

    public static final int MODE_TROLL = 0, MODE_NEUTRAL = 1, MODE_CHILL = 2;

    private static final String TAG_DOMESTICATED = "TotoDomesticated";

    private final TotoState state;
    private final TotoMemory memory;
    private final TotoMLP mlp;
    private double[] lastPerception = new double[TotoMLP.INPUT_SIZE];
    private int motishSoundCooldown = 0;
    private int voiceBusyUntil = 0;   // tick hasta el que esta "hablando" (evita audios encimados)
    private int swell = 0, oldSwell = 0;  // lo que ve el cliente, para animar suave
    private int heldItemClearAt = 0;  // tick en que se le quita el item de la mano (0 = nada pendiente)

    /** false = salvaje (deambula, la IA no corre). true = ya recibio su primera motish. */
    private boolean domesticated = false;

    // Aprendizaje de preferencias de regalos y objetos que Toto dejó cerca del jugador.
    private final TotoGiftLearner giftLearner = new TotoGiftLearner();
    private int giftCooldown = 10;
    private final List<PendingGift> pendingGifts = new ArrayList<>();

    private record PendingGift(ItemEntity item, TotoGiftLearner.Category category, long createdAt) {}

    public TotoEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.state = new TotoState();
        this.memory = new TotoMemory();
        this.mlp = new TotoMLP();
        // Puede abrir puertas de madera (las de hierro y las trampillas siguen siendo refugio)
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
        // Lo que sostiene temporalmente (arco, motish) nunca se suelta
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_MODE, MODE_NEUTRAL);
        this.entityData.define(DATA_SWELL, 0);
    }

    /** Solo se llama desde el servidor (TrollExplodeGoal). */
    public void setSwell(int ticks) {
        this.entityData.set(DATA_SWELL, ticks);
    }

    /** 0.0 = normal, 1.0 = a punto de explotar. Lo usa el renderer. */
    public float getSwellProgress(float partialTick) {
        return Mth.lerp(partialTick, (float) oldSwell, (float) swell)
                / (float) TotoTuning.TROLL_EXPLOSION_FUSE_TICKS;
    }

    public int getMode() {
        return this.entityData.get(DATA_MODE);
    }

    public boolean isDomesticated() {
        return domesticated;
    }

    /** Salvaje siempre se ve neutral. Domesticado: segun la confianza. */
    private void updateMode() {
        int mode = MODE_NEUTRAL;
        if (domesticated) {
            double c = state.getConfianza();
            mode = c < TotoTuning.TROLL_BELOW ? MODE_TROLL
                    : (c > TotoTuning.CHILL_ABOVE ? MODE_CHILL : MODE_NEUTRAL);
        }
        if (mode != getMode()) {
            this.entityData.set(DATA_MODE, mode);
        }
    }

    /** Troll: domesticado y con confianza baja. Es invulnerable y persigue al jugador. */
    public boolean isTroll() {
        return domesticated && getMode() == MODE_TROLL;
    }

    /** En chill y troll se mueve por su cuenta hacia el jugador; en neutral y salvaje deambula. */
    private boolean isFollowingMode() {
        return domesticated && getMode() != MODE_NEUTRAL;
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
        // Sigue al jugador que lleva motish en la mano (salvaje, neutral y chill)
        this.goalSelector.addGoal(1, new TemptGoal(this, 1.1D, Ingredient.of(ModItems.MOTISH), false));
        // Troll: corre a comerse una motish tirada (asi se le puede calmar desde lejos)
        this.goalSelector.addGoal(1, new EatDroppedMotishGoal(this));
        // Troll: se infla y explota (sin romper bloques). Prioridad sobre perseguir
        this.goalSelector.addGoal(1, new TrollExplodeGoal(this));
        // Troll: persigue y golpea. Con motish en la mano el TemptGoal tiene prioridad y lo calma
        this.goalSelector.addGoal(2, new TrollHarassGoal(this));
        // Troll: nieve, huevos y flechas con efecto (sin banderas: corre a la vez que persigue)
        this.goalSelector.addGoal(2, new TrollPrankGoal(this));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        // Deambular tipo aldeano, salvo cuando esta en modo "seguir"
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D) {
            @Override
            public boolean canUse() {
                return !isFollowingMode() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !isFollowingMode() && super.canContinueToUse();
            }
        });
        // Abre y cierra puertas de madera
        this.goalSelector.addGoal(6, new OpenDoorGoal(this, true));
    }

    @Override
    public void tick() {
        super.tick();
        this.oldSwell = this.swell;
        this.swell = this.entityData.get(DATA_SWELL);
        if (!this.level().isClientSide) {
            // Quita el item temporal de la mano (arco al disparar, etc.)
            if (heldItemClearAt != 0 && this.tickCount >= heldItemClearAt) {
                this.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                heldItemClearAt = 0;
            }

            if (this.tickCount % 20 == 0) {
                updateMode();
                reactToMotish();
                // Salvaje: solo deambula. La IA corre despues de la primera motish.
                if (domesticated) {
                    updatePhysiology();
                    TotoDecisionTree.DecisionResult decision = TotoDecisionTree.decide(this, this.mlp);
                    this.lastPerception = decision.perception();
                    double reward = TotoActionExecutor.execute(this, decision.action());
                    this.mlp.train(decision.action(), reward);
                    updateOverheadLabel(decision.action());
                    updateGifts();
                }
            }
        }
    }


    /**
     * Actualiza los regalos pendientes y, cuando corresponde, deja uno cerca del jugador.
     * Este método se ejecuta una vez por segundo desde tick().
     */
    private void updateGifts() {
        if (!(this.level() instanceof ServerLevel sl)) return;

        // 1) Evaluar regalos pendientes: aprender de lo que hizo el jugador.
        long now = sl.getGameTime();
        Iterator<PendingGift> it = pendingGifts.iterator();
        while (it.hasNext()) {
            PendingGift g = it.next();
            if (!g.item().isAlive()) {
                giftLearner.learn(g.category(), TotoTuning.GIFT_PICKED_REWARD);
                it.remove();
            } else if (now - g.createdAt() > TotoTuning.GIFT_TIMEOUT_TICKS) {
                giftLearner.learn(g.category(), TotoTuning.GIFT_IGNORED_REWARD);
                it.remove();
            }
        }

        // 2) Dar un regalo nuevo (solo en chill, con jugador cerca).
        if (giftCooldown > 0) {
            giftCooldown--;
            return;
        }
        if (getMode() != MODE_CHILL || pendingGifts.size() >= 3) return;
        Player p = sl.getNearestPlayer(this, 6.0D);
        if (p == null) return;

        giveGift(sl, p);
        giftCooldown = TotoTuning.GIFT_COOLDOWN_SEC;
    }

    private void giveGift(ServerLevel sl, Player player) {
        TotoGiftLearner.Category wanted = giftLearner.choose(this.random);

        LootTable table = sl.getServer().getLootData().getLootTable(TotoMod.id("gameplay/toto_gift"));
        LootParams params = new LootParams.Builder(sl)
                .withParameter(LootContextParams.THIS_ENTITY, this)
                .withParameter(LootContextParams.ORIGIN, this.position())
                .create(LootContextParamSets.GIFT);

        // La tabla es una sola: se tira varias veces hasta que salga algo de la categoría elegida.
        ItemStack gift = ItemStack.EMPTY;
        for (int i = 0; i < 40; i++) {
            List<ItemStack> roll = table.getRandomItems(params);
            if (roll.isEmpty()) continue;
            gift = roll.get(0);
            if (categoryOf(gift) == wanted) break;
        }
        if (gift.isEmpty()) return;

        ItemEntity drop = new ItemEntity(sl, getX(), getY() + 1.0D, getZ(), gift);
        Vec3 dir = player.position().subtract(this.position()).normalize().scale(0.25D);
        drop.setDeltaMovement(dir.x, 0.2D, dir.z);
        drop.setPickUpDelay(10);
        sl.addFreshEntity(drop);

        pendingGifts.add(new PendingGift(drop, categoryOf(gift), sl.getGameTime()));
        this.swing(InteractionHand.MAIN_HAND);
        speak(ModSounds.CHILL);
    }

    private static TotoGiftLearner.Category categoryOf(ItemStack stack) {
        Item item = stack.getItem();
        if (item.isEdible()) return TotoGiftLearner.Category.FOOD;
        if (item instanceof ArmorItem) return TotoGiftLearner.Category.ARMOR;
        if (item instanceof TieredItem || item instanceof BowItem
                || item instanceof ShieldItem || item instanceof ArrowItem) {
            return TotoGiftLearner.Category.TOOLS;
        }
        return TotoGiftLearner.Category.OTHER;
    }

    /** Pone un item en la mano principal y se lo quita pasados unos ticks. */
    public void holdItemFor(ItemStack stack, int ticks) {
        this.setItemInHand(InteractionHand.MAIN_HAND, stack);
        this.heldItemClearAt = this.tickCount + ticks;
    }

    /** Sonido cuando un jugador cercano trae motish en la mano (se revisa 1 vez por segundo). */
    private void reactToMotish() {
        if (motishSoundCooldown > 0) {
            motishSoundCooldown--;
            return;
        }
        Player p = this.level().getNearestPlayer(this, 8.0D);
        if (p != null && (p.getMainHandItem().is(ModItems.MOTISH)
                || p.getOffhandItem().is(ModItems.MOTISH))) {
            speak(ModSounds.MOTISH_NEAR);
            motishSoundCooldown = 8;
        }
    }

    private void updatePhysiology() {
        state.ajustarHambre(TotoTuning.HUNGER_PER_SEC);
        if (this.getNavigation().isInProgress()) {
            state.ajustarEnergia(-0.40D);
        } else {
            state.ajustarEnergia(0.30D);
        }

        if (state.getEnojo() > 0.0D) {
            state.ajustarEnojo(-0.50D);
        }

        // La confianza baja sola, y mas rapido si tiene hambre. Solo la motish la sube.
        double decay = TotoTuning.TRUST_DECAY_PER_SEC;
        if (state.getHambre() > TotoTuning.HUNGRY_THRESHOLD) {
            decay += TotoTuning.TRUST_DECAY_HUNGRY_EXTRA;
        }
        state.ajustarConfianza(-decay);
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

    /**
     * Todo lo que pasa cuando Toto recibe una motish, sea de la mano del jugador o del suelo.
     * feederId puede ser null (motish tirada): se usa el jugador mas cercano.
     */
    public void receiveMotish(UUID feederId) {
        if (this.level().isClientSide) {
            return;
        }
        if (!domesticated) {
            // Primera motish: deja de ser salvaje y empieza neutral
            domesticated = true;
            state.setConfianza(TotoTuning.START_TRUST_ON_TAME);
        } else if (getMode() == MODE_TROLL) {
            // La motish lo calma: deja de trollear y vuelve a neutral
            state.setConfianza(Math.max(state.getConfianza(), TotoTuning.FORGIVEN_TRUST));
            this.getNavigation().stop();
            this.setTarget(null);
        }

        if (feederId == null) {
            Player nearest = this.level().getNearestPlayer(this, 24.0D);
            feederId = nearest != null ? nearest.getUUID() : memory.getBondedPlayerId();
        }

        this.heal(4.0F);
        memory.recordInteraction(
                feederId,
                TotoMemory.InteractionType.FED,
                this.level().getGameTime(),
                state
        );
        this.mlp.train(TotoActionType.SEEK_FOOD, 1.0D);
        updateMode();
        updateOverheadLabel(TotoActionType.SEEK_FOOD);

        // Sonido al recibir motish (y evita que se repita el de "ver motish")
        this.playSound(ModSounds.MOTISH_NEAR, 1.0F, 1.0F);
        voiceBusyUntil = this.tickCount + TotoTuning.VOICE_GAP_TICKS;
        motishSoundCooldown = 8;

        // Humo de fogata que sube despacio al recibir motish
        if (this.level() instanceof ServerLevel serverLevel) {
            for (int i = 0; i < 4; i++) {
                serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        getX() + (this.random.nextDouble() - 0.5D) * 0.6D,
                        getY() + 1.0D,
                        getZ() + (this.random.nextDouble() - 0.5D) * 0.6D,
                        0, 0.0D, 1.0D, 0.0D, 0.07D);
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ModItems.MOTISH)) {
            if (!this.level().isClientSide) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                receiveMotish(player.getUUID());
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    // ---- Voces ----

    /** Lo que dice solo, de vez en cuando, segun su modo. */
    @Override
    protected SoundEvent getAmbientSound() {
        return switch (getMode()) {
            case MODE_TROLL -> ModSounds.TROLL;
            case MODE_CHILL -> ModSounds.CHILL;
            default -> ModSounds.NEUTRAL;
        };
    }

    /** Cada cuantos ticks tiende a hablar (menor = mas seguido). */
    @Override
    public int getAmbientSoundInterval() {
        return switch (getMode()) {
            case MODE_TROLL -> TotoTuning.AMBIENT_INTERVAL_TROLL;
            case MODE_CHILL -> TotoTuning.AMBIENT_INTERVAL_CHILL;
            default -> TotoTuning.AMBIENT_INTERVAL_NEUTRAL;
        };
    }

    /** Lo que dice solo solo suena si no esta en medio de otra frase. */
    @Override
    public void playAmbientSound() {
        if (canSpeak()) {
            super.playAmbientSound();
            voiceBusyUntil = this.tickCount + TotoTuning.VOICE_GAP_TICKS;
        }
    }

    public boolean canSpeak() {
        return this.tickCount >= voiceBusyUntil;
    }

    /** Dice una frase solo si no esta hablando ya. */
    public void speak(SoundEvent sound) {
        if (canSpeak()) {
            this.playSound(sound, 1.0F, 1.0F);
            voiceBusyUntil = this.tickCount + TotoTuning.VOICE_GAP_TICKS;
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.HURT;
    }

    /** Sin variacion de tono: son voces grabadas y no deben sonar mas agudas o graves. */
    @Override
    public float getVoicePitch() {
        return 1.0F;
    }

    /** En modo troll no le hace dano nada, salvo el vacio y /kill. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (isTroll() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean damaged = super.hurt(source, amount);
        // Troll invulnerable: se burla cuando intentas pegarle (speak ya evita repetirse)
        if (!damaged && !this.level().isClientSide && isTroll()
                && source.getEntity() instanceof Player) {
            speak(ModSounds.TROLL);
        }
        if (damaged && !this.level().isClientSide && source.getEntity() instanceof Player attacker) {
            // "Eh, por que me pegas" no debe taparse con otras voces
            voiceBusyUntil = this.tickCount + TotoTuning.VOICE_GAP_TICKS;
            memory.recordInteraction(
                    attacker.getUUID(),
                    TotoMemory.InteractionType.HURT,
                    this.level().getGameTime(),
                    state
            );
            this.mlp.train(TotoActionType.FOLLOW, -0.8D);
            if (domesticated) {
                // Golpearlo lo vuelve troll al instante
                state.setConfianza(Math.min(state.getConfianza(), TotoTuning.TROLL_TRUST_ON_HIT));
            }
            updateMode();
        }
        return damaged;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        TotoPersistence.save(tag, this.state, this.memory, this.mlp);
        tag.putBoolean(TAG_DOMESTICATED, domesticated);
        ListTag q = new ListTag();
        for (int i = 0; i < giftLearner.size(); i++) {
            q.add(DoubleTag.valueOf(giftLearner.getValue(i)));
        }
        tag.put("TotoGiftQ", q);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        TotoPersistence.load(tag, this.state, this.memory, this.mlp);
        this.domesticated = tag.getBoolean(TAG_DOMESTICATED);
        ListTag q = tag.getList("TotoGiftQ", Tag.TAG_DOUBLE);
        for (int i = 0; i < q.size() && i < giftLearner.size(); i++) {
            giftLearner.setValue(i, q.getDouble(i));
        }
        updateMode();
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