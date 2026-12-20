package com.smartanimals.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(net.minecraft.world.entity.ai.Brain.class)
public interface BrainSensorAccessor {
    @Accessor("sensors")
    Map<SensorType<? extends Sensor<? super LivingEntity>>, Sensor<? super LivingEntity>>
    smartAnimals$getSensors();
}
