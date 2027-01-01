package com.jehomestead.item;

import net.minecraft.world.item.Item;

/**
 * A flavor of ice cream: a scoop, and a crepe that is loaded with one.
 *
 * @param name also the start of both items' ids
 * @param from what gives the flavor, and how many of it
 */
public record IceCream(String name, Item from, int count, Item scoop, Item crepe) {
}
