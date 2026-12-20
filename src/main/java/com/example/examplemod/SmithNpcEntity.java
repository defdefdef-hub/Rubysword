package com.example.examplemod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class SmithNpcEntity extends PathfinderMob {

    private static final EntityDataAccessor<String> ROLE_KEY =
            SynchedEntityData.defineId(SmithNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> UNIVERSE_CODE =
            SynchedEntityData.defineId(SmithNpcEntity.class, EntityDataSerializers.STRING);

    public SmithNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ROLE_KEY, "rick");
        builder.define(UNIVERSE_CODE, "C-137");
    }

    public void configureFamilyMember(String universeCode, String roleKey, String displayName) {
        this.entityData.set(UNIVERSE_CODE, universeCode);
        this.entityData.set(ROLE_KEY, roleKey);
        this.setCustomName(Component.literal(displayName));
        this.setCustomNameVisible(true);
    }

    public String getRoleKey() {
        return this.entityData.get(ROLE_KEY);
    }

    public String getUniverseCode() {
        return this.entityData.get(UNIVERSE_CODE);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("SmithRole", getRoleKey());
        tag.putString("UniverseCode", getUniverseCode());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SmithRole")) {
            this.entityData.set(ROLE_KEY, tag.getString("SmithRole"));
        }
        if (tag.contains("UniverseCode")) {
            this.entityData.set(UNIVERSE_CODE, tag.getString("UniverseCode"));
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide && hand == InteractionHand.MAIN_HAND) {
            String code = getUniverseCode();
            SmithFamilyData.Family family = SmithFamilyData.forUniverse(code);
            String line = switch (getRoleKey()) {
                case "morty" -> family.morty() + ": О боже, " + code + ", портальная пушка лежит в сундуке в гараже!";
                case "beth" -> family.beth() + ": Не трогай приборы в гараже, я оперирую.";
                case "jerry" -> family.jerry() + ": А ты точно уверен, что это не пчеловодческая вселенная?";
                case "summer" -> family.summer() + ": Проходи через дверь в гараж, там пушка.";
                default -> family.rick() + ": *ик* Добро пожаловать в " + code + ", пушка в гараже.";
            };
            player.sendSystemMessage(Component.literal(line));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }
}