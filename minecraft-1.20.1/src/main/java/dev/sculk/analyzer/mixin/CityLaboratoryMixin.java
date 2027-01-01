package dev.sculk.analyzer.mixin;
import dev.sculk.analyzer.ResearchLab;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;
import java.util.function.Predicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Structure.class)
abstract class CityLaboratoryMixin {
    @Inject(method="createStructureStart",at=@At("RETURN"),cancellable=true)
    private void sculk$addLab(DynamicRegistryManager registries,ChunkGenerator generator,BiomeSource biomeSource,NoiseConfig noise,StructureTemplateManager templates,long seed,ChunkPos chunk,int references,HeightLimitView height,Predicate<RegistryEntry<Biome>> predicate,CallbackInfoReturnable<StructureStart> ci) {
        var start=ci.getReturnValue();
        if(start!=null && start.hasChildren() && new net.minecraft.util.Identifier("minecraft","ancient_city").equals(registries.get(RegistryKeys.STRUCTURE).getId((Structure)(Object)this)))
            ci.setReturnValue(ResearchLab.attach(start,templates,seed));
    }
}
