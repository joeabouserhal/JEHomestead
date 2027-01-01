package com.jehomestead.item;

import java.util.List;
import java.util.stream.Stream;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/** What foods give when they are eaten. Each kind of food has its own effect, always at level I. */
public final class FoodBuffs {
	// Sweets help with digging.
	public static final Consumable SWEET = food(MobEffects.HASTE, 60);
	public static final Consumable SMALL_SWEET = food(MobEffects.HASTE, 30);
	public static final Consumable BIG_SWEET = food(MobEffects.HASTE, 180);

	// Meals. Beef and mutton make strong, fish helps under water, and the others give two extra hearts.
	public static final Consumable RED_MEAT = food(MobEffects.STRENGTH, 180);
	public static final Consumable LIGHT_RED_MEAT = food(MobEffects.STRENGTH, 90);
	public static final Consumable MEAL = food(MobEffects.ABSORPTION, 300);
	public static final Consumable LIGHT_MEAL = food(MobEffects.ABSORPTION, 90);
	public static final Consumable FISH = food(MobEffects.WATER_BREATHING, 180);
	public static final Consumable LIGHT_FISH = food(MobEffects.WATER_BREATHING, 90);
	public static final Consumable RABBIT = food(MobEffects.JUMP_BOOST, 180);
	public static final Consumable LIGHT_RABBIT = food(MobEffects.JUMP_BOOST, 90);

	// Bowls heal. This is short, because it gives a heart every 5 seconds.
	public static final Consumable SOUP = food(MobEffects.REGENERATION, 15);
	public static final Consumable SALAD = food(MobEffects.REGENERATION, 10);

	// Drinks
	public static final Consumable CITRUS_DRINK = drink(120, MobEffects.SPEED);
	public static final Consumable FRUIT_DRINK = drink(120, MobEffects.JUMP_BOOST);
	public static final Consumable GLOWING_DRINK = drink(120, MobEffects.NIGHT_VISION);
	public static final Consumable SMOOTHIE = drink(120, MobEffects.SPEED, MobEffects.JUMP_BOOST);
	/** From one kind of fruit or from any. */
	public static final Consumable SIMPLE_SMOOTHIE = drink(60, MobEffects.SPEED, MobEffects.JUMP_BOOST);

	/** A drink and a sweet. */
	public static final Consumable MILKSHAKE = drink(120, MobEffects.SPEED, MobEffects.HASTE);

	// Special foods
	public static final Consumable CHOCOLATE = food(MobEffects.SPEED, 60);
	public static final Consumable CHORUS = food(MobEffects.SLOW_FALLING, 60);
	public static final Consumable FUNGUS = food(MobEffects.FIRE_RESISTANCE, 60);
	public static final Consumable GLOW_BERRY = food(MobEffects.NIGHT_VISION, 60);

	private FoodBuffs() {
	}

	/** The effects that a food or drink always gives. */
	public static List<MobEffectInstance> of(Consumable consumable) {
		return consumable.onConsumeEffects().stream()
				.flatMap(effect -> effect instanceof ApplyStatusEffectsConsumeEffect given && given.probability() == 1 ? given.effects().stream() : Stream.empty())
				.toList();
	}

	private static Consumable food(Holder<MobEffect> effect, int seconds) {
		return give(Consumables.defaultFood(), seconds, effect);
	}

	@SafeVarargs
	private static Consumable drink(int seconds, Holder<MobEffect>... effects) {
		return give(Consumables.defaultDrink(), seconds, effects);
	}

	@SafeVarargs
	private static Consumable give(Consumable.Builder consumable, int seconds, Holder<MobEffect>... effects) {
		return consumable
				.onConsume(new ApplyStatusEffectsConsumeEffect(Stream.of(effects).map(effect -> new MobEffectInstance(effect, seconds * 20)).toList()))
				.build();
	}
}
