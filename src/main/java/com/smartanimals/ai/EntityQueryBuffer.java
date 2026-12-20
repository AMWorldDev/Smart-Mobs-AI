package com.smartanimals.ai;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

final class EntityQueryBuffer<T extends Entity> {

    private final EntityTypeTest<Entity, T> typeTest;
    private final List<T> entities = new ArrayList<>();

    EntityQueryBuffer(Class<T> entityClass) {
        this.typeTest = EntityTypeTest.forClass(entityClass);
    }

    List<T> find(Level level, AABB bounds) {
        this.entities.clear();
        level.getEntities(this.typeTest, bounds, entity -> true, this.entities);
        return this.entities;
    }

    List<T> find(Level level, AABB bounds, Predicate<? super T> predicate) {
        this.entities.clear();
        level.getEntities(this.typeTest, bounds, predicate, this.entities);
        return this.entities;
    }
}
