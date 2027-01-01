package io.github.azenenen.burfinal.encounter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/** One stage of a fight while it is going on. */
final class StageRun {

    private static final Color OPEN = Color.fromRGB(0xFFD166);
    private static final Color DONE = Color.fromRGB(0x5EE6A8);

    private final Encounter encounter;
    private final Stage stage;
    private final int number;
    private final List<Block> places;
    private final int needed;
    private final Random random;
    private final Set<Integer> touched = new HashSet<>();
    private final List<Integer> order = new ArrayList<>();
    private final List<LivingEntity> guards = new ArrayList<>();
    private int next;
    private int wave = -1;
    private int age;
    private int drawn;
    private int quiet;
    private boolean finished;

    StageRun(Encounter encounter, Stage stage, int number, List<Block> places, Random random) {
        this.encounter = encounter;
        this.stage = stage;
        this.number = number;
        this.places = places;
        this.random = random;
        this.needed = stage.count() == 0 ? places.size() : Math.min(stage.count(), places.size());
        if (stage.type() == Stage.Type.SEQUENCE) {
            for (int i = 0; i < places.size(); i++) {
                order.add(i);
            }
            Collections.shuffle(order, random);
        }
        if (stage.keep() && encounter.site() != null) {
            for (int i = 0; i < places.size(); i++) {
                if (encounter.site().progress(key(i)) > 0) {
                    touched.add(i);
                }
            }
        }
    }

    private String key(int place) {
        return key(number, place);
    }

    /** Under which name a building remembers that something was touched. */
    static String key(int stage, int place) {
        return "stage/" + stage + "/" + place;
    }

    /** What is still to be touched. Not for a sequence, where finding out which one is next is the point. */
    List<Block> open() {
        return finished || stage.type() != Stage.Type.TOUCH ? List.of()
                : java.util.stream.IntStream.range(0, places.size()).filter(place -> !touched.contains(place)).mapToObj(places::get).toList();
    }

    Stage stage() {
        return stage;
    }

    boolean finished() {
        return finished;
    }

    int done() {
        return stage.type() == Stage.Type.SEQUENCE ? next : stage.type() == Stage.Type.WAVES ? Math.max(0, wave) : touched.size();
    }

    int all() {
        return stage.type() == Stage.Type.WAVES ? stage.waves().size() : needed;
    }

    /** Called once every tick. */
    void tick() {
        if (finished) {
            return;
        }
        switch (stage.type()) {
            case TOUCH -> {
                if (touched.size() >= needed) {
                    finished = true;
                } else if (stage.within() > 0 && !touched.isEmpty() && age >= stage.within()) {
                    forget();
                    encounter.tell("encounter.too-slow");
                }
            }
            case SEQUENCE -> sequence();
            case WAVES -> waves();
            case BOSS -> {
                if (age == 0 && !encounter.summonBoss(stage.boss(), encounter.spawnPoint(), 6)) {
                    encounter.fail("the boss " + stage.boss() + " of a stage could not appear");
                } else if (age > 5 && encounter.othersDefeated()) {
                    finished = true;
                }
            }
            case OPEN -> {
                encounter.open(places);
                finished = true;
            }
            case WAIT -> finished = age >= stage.time();
        }
        if (drawn++ % 10 == 0 && (stage.type() == Stage.Type.TOUCH || stage.type() == Stage.Type.SEQUENCE)) {
            for (int i = 0; i < places.size(); i++) {
                var done = stage.type() == Stage.Type.TOUCH ? touched.contains(i) : order.indexOf(i) < next;
                encounter.show(Particle.DUST, places.get(i).getLocation().add(0.5, 1.3, 0.5), 3, 0.25, 0, done ? DONE : OPEN);
            }
        }
        // While nobody has begun, the time does not run.
        age += stage.type() == Stage.Type.TOUCH && touched.isEmpty() ? 0 : 1;
    }

    // --- Touching ---

    /** @return whether the block belongs to this stage */
    boolean touch(Player player, Block block) {
        var place = places.indexOf(block);
        if (place < 0 || finished) {
            return place >= 0;
        }
        if (stage.type() == Stage.Type.TOUCH) {
            if (touched.contains(place)) {
                return true;
            }
            if (stage.item() != null && !encounter.pay(player, stage.item())) {
                return true;
            }
            touched.add(place);
            if (stage.keep() && encounter.site() != null) {
                encounter.remember(key(place), 1);
            }
            encounter.objective(player, 1);
            effect(block, 0.8f + 0.7f * touched.size() / Math.max(1, needed));
            if (needed > 1) {
                encounter.tell("encounter.touched", "done", touched.size(), "all", needed);
            }
            return true;
        }
        if (stage.type() == Stage.Type.SEQUENCE) {
            answer(player, block, place);
            return true;
        }
        return false;
    }

    private void effect(Block block, float pitch) {
        var at = block.getLocation().add(0.5, 1, 0.5);
        encounter.play(Sound.sound(org.bukkit.Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, Sound.Source.BLOCK, 1, pitch), at);
        encounter.show(Particle.ENCHANT, at, 40, 0.6, 0.4, OPEN);
    }

    private void forget() {
        touched.clear();
        age = 0;
        if (stage.keep()) {
            for (int i = 0; i < places.size(); i++) {
                encounter.remember(key(i), 0);
            }
        }
    }

    // --- The puzzle with the bells ---

    private static final int STEP = 14;

    private void sequence() {
        // The order is shown again and again, but never while somebody is answering.
        var length = order.size() * STEP + 120;
        var time = age % length;
        if (next > 0 && ++quiet > 200) {
            next = 0;
            quiet = 0;
        }
        if (next == 0 && time % STEP == 0 && time / STEP < order.size()) {
            var index = time / STEP;
            var at = places.get(order.get(index)).getLocation().add(0.5, 1, 0.5);
            encounter.play(Sound.sound(org.bukkit.Sound.BLOCK_BELL_USE, Sound.Source.BLOCK, 2, pitch(order.get(index))), at);
            encounter.show(Particle.NOTE, at.clone().add(0, 0.6, 0), 6, 0.3, 1, OPEN);
            encounter.show(Particle.END_ROD, at, 16, 0.4, 0.05, OPEN);
        }
        finished = next >= order.size();
    }

    private static float pitch(int place) {
        return (float) Math.pow(2, (place * 3 % 12 - 6) / 12.0);
    }

    private void answer(Player player, Block block, int place) {
        quiet = 0;
        var at = block.getLocation().add(0.5, 1, 0.5);
        if (order.get(next) == place) {
            next++;
            encounter.play(Sound.sound(org.bukkit.Sound.BLOCK_BELL_RESONATE, Sound.Source.BLOCK, 1.5f, pitch(place)), at);
            encounter.objective(player, 1);
            encounter.tell("encounter.touched", "done", next, "all", order.size());
        } else {
            next = 0;
            age = 0;
            encounter.play(Sound.sound(org.bukkit.Sound.BLOCK_BELL_USE, Sound.Source.BLOCK, 2, 0.5f), at);
            encounter.show(Particle.SMOKE, at, 20, 0.4, 0.02, OPEN);
            encounter.tell("encounter.sequence-wrong");
        }
    }

    // --- Guards ---

    private void waves() {
        guards.removeIf(guard -> !guard.isValid());
        // Those that fell out of the world or hide somewhere must not stop everything.
        if (!guards.isEmpty() && age < 2_400) {
            return;
        }
        guards.forEach(LivingEntity::remove);
        guards.clear();
        if (++wave >= stage.waves().size()) {
            finished = true;
            return;
        }
        age = 0;
        if (stage.waves().size() > 1) {
            encounter.tell("encounter.wave", "wave", wave + 1, "waves", stage.waves().size());
        }
        for (var group : stage.waves().get(wave).groups()) {
            // A few more for every player, up to twice as many.
            var count = (int) Math.round(group.count().whole(random) * Math.min(2, 1 + 0.25 * (encounter.players() - 1)));
            for (int i = 0; i < count; i++) {
                var at = places.isEmpty() ? encounter.spawnPoint() : places.get(random.nextInt(places.size())).getLocation().add(0.5, 1, 0.5);
                guards.addAll(encounter.guard(group.minion(), at, places.isEmpty() ? 7 : 3));
            }
        }
    }

    void close() {
        guards.forEach(LivingEntity::remove);
        guards.clear();
    }
}
