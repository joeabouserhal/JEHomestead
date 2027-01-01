package com.jehomestead.item;

import net.minecraft.world.item.Item;

/**
 * A flavor of ice cream: a scoop, and what is made with it in every flavor.
 *
 * @param name also part of every item's id
 * @param from what gives the flavor, and how many of it
 */
public record IceCream(String name, Item from, int count, Item scoop, Item cone, Item crepe, Item milkshake) {
}
