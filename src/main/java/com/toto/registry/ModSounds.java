package com.toto.registry;

import com.toto.TotoMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public class ModSounds {
    // Cada evento agrupa varios .ogg; el juego elige uno al azar (se define en sounds.json)
    public static final SoundEvent MOTISH_NEAR = register("toto.motish_near"); // ve o recibe motish
    public static final SoundEvent HURT = register("toto.hurt");               // lo golpean
    public static final SoundEvent NEUTRAL = register("toto.neutral");         // habla en neutral / salvaje
    public static final SoundEvent TROLL = register("toto.troll");             // habla y se burla en troll
    public static final SoundEvent CHILL = register("toto.chill");             // habla en chill

    private static SoundEvent register(String name) {
        ResourceLocation id = TotoMod.id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    // Llamar desde onInitialize para registrar los sonidos antes de que se cierre el registro
    public static void register() {
    }
}
