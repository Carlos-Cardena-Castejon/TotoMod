package com.toto.ai;

/**
 * Todos los numeros de balance de Toto en un solo lugar.
 * Para cambiar el ritmo de la demo, solo se editan estas constantes.
 */
public final class TotoTuning {
    private TotoTuning() {
    }

    // Umbrales de confianza que definen el modo
    public static final double TROLL_BELOW = 30.0D;   // menor a esto: troll
    public static final double CHILL_ABOVE = 70.0D;   // mayor a esto: chill

    // Confianza al domesticarlo. La primera motish suma ademas +8 (FED), asi que empieza en 60
    public static final double START_TRUST_ON_TAME = 52.0D;

    // Ritmo (valores por segundo)
    public static final double HUNGER_PER_SEC = 0.25D;
    public static final double TRUST_DECAY_PER_SEC = 0.10D;         // la confianza baja sola
    public static final double TRUST_DECAY_HUNGRY_EXTRA = 0.10D;    // y mas rapido con hambre
    public static final double HUNGRY_THRESHOLD = 50.0D;            // hambre a partir de la cual pesa

    // Troll
    public static final double TROLL_TRUST_ON_HIT = 20.0D;   // si lo golpeas, la confianza cae a esto (troll al instante)
    public static final double FORGIVEN_TRUST = 40.0D;       // una motish a un troll lo sube a esto como minimo (+8 de FED = neutral)
    public static final double TROLL_CHASE_RANGE = 24.0D;    // distancia a la que detecta al jugador
    public static final double TROLL_CHASE_SPEED = 0.85D;    // velocidad al perseguir (bajala si no puedes dejarlo atras corriendo)
    public static final double TROLL_HIT_DAMAGE = 2.0D;      // 1 corazon por golpe
    public static final int TROLL_HIT_COOLDOWN_TICKS = 50;   // ~2.5 s entre golpes (20 ticks = 1 s)
    public static final float TROLL_MERCY_HEALTH = 2.0F;     // si el jugador tiene esta vida (2 corazones) o menos, el troll ya no le hace dano

    // Troleos a distancia (bolas de nieve y huevos)
    public static final int TROLL_THROW_COOLDOWN_TICKS = 70; // ~3.5 s entre lanzamientos (mas hasta 2 s al azar)
    public static final double TROLL_THROW_MIN_DIST = 4.0D;  // no lanza si esta mas cerca (ahi golpea)
    public static final double TROLL_THROW_MAX_DIST = 16.0D;
    public static final float TROLL_EGG_CHANCE = 0.25F;      // probabilidad de que lance huevo en vez de nieve

    // Si el jugador se encierra: el troll se rinde un rato
    public static final int TROLL_GIVE_UP_TICKS = 300;       // 15 s cerca pero sin poder llegar al jugador
    public static final int TROLL_BORED_TICKS = 1200;        // 60 s sin perseguir (deambula)

    // Motish tirada: el troll la busca y se calma al comerla
    public static final double EAT_DROPPED_RANGE = 14.0D;

    // Troleos a distancia (bolas de nieve, huevos, flechas)
    public static final double TROLL_RANGED_MIN_DIST = 3.0D;         // mas cerca que esto solo golpea
    public static final double TROLL_RANGED_MAX_DIST = 20.0D;
    public static final int TROLL_RANGED_COOLDOWN_TICKS = 80;        // ~4 s entre travesuras (mas un extra al azar)
    public static final double TROLL_ARROW_DAMAGE = 1.0D;            // flecha de dano: ~1 corazon
    public static final int TROLL_ARROW_POISON_TICKS = 100;          // 5 s de veneno (el veneno nunca mata)
    public static final int TROLL_ARROW_LEVITATION_TICKS = 60;       // 3 s de levitacion (el shulker da 10 s)

    // Explosion del troll (no rompe bloques ni destruye items; solo daña y empuja a jugadores con vista directa)
    public static final double TROLL_EXPLOSION_TRIGGER_DIST = 5.0D;  // se infla cuando estas a esta distancia
    public static final double TROLL_EXPLOSION_RADIUS = 4.0D;
    public static final double TROLL_EXPLOSION_MAX_DAMAGE = 8.0D;    // a quemarropa: 4 corazones; baja con la distancia
    public static final double TROLL_EXPLOSION_KNOCKBACK = 1.3D;
    public static final int TROLL_EXPLOSION_FUSE_TICKS = 30;         // 1.5 s de aviso mientras se hincha
    public static final int TROLL_EXPLOSION_COOLDOWN_TICKS = 500;    // ~25 s entre explosiones (mas un extra al azar)

    // Regalos del chill y su aprendizaje (TotoGiftLearner)
    public static final double GIFT_PICKED_REWARD = 1.0D;    // el jugador recogio el regalo
    public static final double GIFT_IGNORED_REWARD = -0.3D;  // lo dejo tirado hasta que expiro
    public static final int GIFT_TIMEOUT_TICKS = 600;        // 30 s para recogerlo
    public static final int GIFT_COOLDOWN_SEC = 40;          // segundos entre regalos

    // Busca motish tirada a esta distancia (solo el troll, para poder calmarlo con un lanzamiento)
    public static final double MOTISH_SEEK_RANGE = 12.0D;

    // Voces. Menor intervalo = habla mas seguido (el tiempo real es el intervalo mas unos segundos al azar)
    public static final int AMBIENT_INTERVAL_TROLL = 60;
    public static final int AMBIENT_INTERVAL_NEUTRAL = 50;
    public static final int AMBIENT_INTERVAL_CHILL = 80;
    // Despues de decir algo no dice otra cosa durante este tiempo (para que no se pisen los audios)
    public static final int VOICE_GAP_TICKS = 40;            // 2 s; subelo si tus audios duran mas
}