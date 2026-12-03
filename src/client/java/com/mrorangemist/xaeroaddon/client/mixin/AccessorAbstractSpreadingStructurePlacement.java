package com.mrorangemist.xaeroaddon.client.mixin;

import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

@Mixin(AbstractSpreadingStructurePlacement.class)
public interface AccessorAbstractSpreadingStructurePlacement {

	@Accessor("exclusionZone")
	Optional<AbstractSpreadingStructurePlacement.ExclusionZone> getExclusionZone();
}
