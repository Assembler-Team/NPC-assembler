//? if <1.21.9 {
package net.to0pa.npc_assembler.impl.backport.mannequin;

import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.Platform;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class Mannequins {
    public static Supplier<EntityType<Mannequin>> MANNEQUIN;

    private Mannequins() {}

    public static void init() {
        MANNEQUIN = Platform.INSTANCE.register(BuiltInRegistries.ENTITY_TYPE, "mannequin", () -> {
            EntityType.Builder<Mannequin> builder = EntityType.Builder.of(Mannequin::create, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(32)
                    .updateInterval(2);
            //? if >=1.21 {
            builder = builder.eyeHeight(1.62F);
            //?}
            return builder.build(NpcAssembler.id("mannequin").toString());
        });
        Platform.INSTANCE.registerLivingAttributes(MANNEQUIN, () -> Mannequin.createAttributes().build());
    }
}
//?}
