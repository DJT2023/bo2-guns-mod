package com.example.bo2guns;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class Bo2Guns implements ModInitializer {
    public static Item AMMO;

    @Override
    public void onInitialize() {
        AMMO = register("ammo_clip", new Item(new Item.Settings()));
        gun("five_seven", 5f, 6, 20, 40, 1, 0.015f, 25);
        gun("mp7", 3.5f, 3, 40, 35, 1, 0.035f, 40);
        gun("an94", 6f, 4, 30, 70, 1, 0.015f, 45);
        gun("m27", 5f, 3, 30, 60, 1, 0.02f, 40);
        gun("fal", 9f, 7, 20, 80, 1, 0.01f, 45);
        gun("r870_mcs", 3f, 18, 8, 18, 8, 0.1f, 50);
        gun("lsat", 5f, 3, 100, 60, 1, 0.04f, 100);
        gun("dsr50", 30f, 30, 5, 150, 1, 0.0f, 60);
    }

    private static void gun(String id, float damage, int delay, int mag, int range,
                            int pellets, float spread, int reload) {
        register(id, new GunItem(new Item.Settings().maxDamage(mag + 1),
                damage, delay, mag, range, pellets, spread, reload));
    }

    private static Item register(String id, Item item) {
        Registry.register(Registries.ITEM, Identifier.of("bo2guns", id), item);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.add(item));
        return item;
    }
}
