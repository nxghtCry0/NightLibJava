// src/main/java/dev/nightlib/asset/NightIcon.java
package dev.nightlib.asset;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.Objects;
import java.util.function.Supplier;

public interface NightIcon {
    Identifier texture();

    default ItemStack itemStack() {
        return ItemStack.EMPTY;
    }

    default Identifier blockOrItemId() {
        return null;
    }

    default int fallbackColor() {
        return 0xFF2AA8FF;
    }

    default boolean isItemIcon() {
        return false;
    }

    static NightIcon of(Identifier texture) {
        return new TextureIcon(Objects.requireNonNull(texture, "texture"));
    }

    static NightIcon of(String namespace, String path) {
        return new TextureIcon(Identifier.fromNamespaceAndPath(namespace, path));
    }

    static NightIcon ofItem(Item item) {
        Objects.requireNonNull(item, "item");
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        return new ItemStackIcon(() -> new ItemStack(item), id, 0xFF2AA8FF);
    }

    static NightIcon ofBlock(Block block, int fallbackColor) {
        Objects.requireNonNull(block, "block");
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return new ItemStackIcon(() -> new ItemStack(block.asItem()), id, fallbackColor);
    }

    static NightIcon ofStack(Supplier<ItemStack> supplier, Identifier id, int fallbackColor) {
        return new ItemStackIcon(Objects.requireNonNull(supplier, "supplier"), id, fallbackColor);
    }

    record TextureIcon(Identifier texture) implements NightIcon {
    }

    record ItemStackIcon(
        Supplier<ItemStack> stackSupplier,
        Identifier resourceId,
        int fallbackColor
    ) implements NightIcon {
        @Override
        public Identifier texture() {
            return LucideIcon.CUBOID.texture();
        }

        @Override
        public ItemStack itemStack() {
            ItemStack stack = stackSupplier.get();
            return stack != null ? stack : ItemStack.EMPTY;
        }

        @Override
        public Identifier blockOrItemId() {
            return resourceId;
        }

        @Override
        public boolean isItemIcon() {
            return true;
        }
    }
}
