package dev.sculk.analyzer.mixin;
import dev.sculk.analyzer.ResearchLab;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import java.util.function.Predicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Structure.class)
abstract class CityLaboratoryMixin {
    @Inject(method="generate",at=@At("RETURN"),cancellable=true)
    private void sculk$addLab(Holder<Structure> holder,ResourceKey<Level> dimension,RegistryAccess registries,ChunkGenerator generator,BiomeSource biomeSource,Climate.Sampler sampler,RandomState noise,StructureTemplateManager templates,long seed,ChunkPos chunk,int references,LevelHeightAccessor height,Predicate<Holder<Biome>> predicate,CallbackInfoReturnable<StructureStart> ci) {
        var start=ci.getReturnValue();
        if(start!=null && start.isValid() && net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft","ancient_city").equals(registries.lookupOrThrow(Registries.STRUCTURE).getKey((Structure)(Object)this)))
            ci.setReturnValue(ResearchLab.attach(start,templates,seed));
    }
}
