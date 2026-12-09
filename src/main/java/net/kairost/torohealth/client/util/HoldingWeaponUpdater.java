package net.kairost.torohealth.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.IceBallItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.WindChargeItem;
import net.kairost.torohealth.ToroHealth;
import net.kairost.torohealth.config.ModConfig;



public class HoldingWeaponUpdater {
    public static void update() {
        if (ModConfig.InWorldBarVisibilityMode.NONE.equals(ToroHealth.getConfig().inWorldBarOptions.inWorldBarVisibilityMode))
            return;
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) {
            ToroHealth.setHoldingWeapon(false);
            return;
        }
        ToroHealth.setHoldingWeapon(isWeapon(player.getMainHandItem()) || isWeapon(player.getOffhandItem()));
    }

    private static boolean isWeapon(ItemStack itemStack) {
        Item item = itemStack.getItem();
        return item instanceof BowItem
            || item instanceof CrossbowItem
            || item instanceof ThrowablePotionItem
            || item instanceof TridentItem
            || item instanceof EndCrystalItem
            || item instanceof MaceItem
            || item instanceof WindChargeItem
            || item instanceof IceBallItem
            || itemStack.is(ItemTags.SWORDS)
            || itemStack.is(ItemTags.SPEARS)
            || itemStack.is(ItemTags.WEAPON_ENCHANTABLE)
            || itemStack.is(ItemTags.SHARP_WEAPON_ENCHANTABLE)
            || itemStack.is(ItemTags.AXES)
            || itemStack.is(ItemTags.BOW_ENCHANTABLE)
            || itemStack.is(ItemTags.CROSSBOW_ENCHANTABLE)
            || itemStack.is(ItemTags.TRIDENT_ENCHANTABLE)
            || itemStack.is(ItemTags.MACE_ENCHANTABLE);
    }
}
