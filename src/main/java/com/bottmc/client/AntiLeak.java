package com.bottmc.client;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class AntiLeak {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("bottclient", "antileak");

    public static void register() {
        ResourceLoader.registerBuiltinPack(ID, FabricLoader.getInstance().getModContainer("bottclient").orElseThrow(),
                Component.literal("BOTT Anti-Leak"), PackActivationType.NORMAL);
    }

    public static boolean on() {
        return Minecraft.getInstance().getResourcePackRepository().getSelectedIds().contains(ID.toString());
    }

    public static void toggle() {
        Minecraft c = Minecraft.getInstance();
        var packs = c.getResourcePackRepository();
        if (on()) packs.removePack(ID.toString());
        else packs.addPack(ID.toString());
        c.options.updateResourcePacks(packs); // saves the choice and reloads textures
    }
}
