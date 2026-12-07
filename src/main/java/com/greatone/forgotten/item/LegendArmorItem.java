package com.greatone.forgotten.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** เกราะ: โบนัสเซ็ตอยู่ใน CommonEvents (ตรวจเมื่อสวมครบ 4 ชิ้น) */
public class LegendArmorItem extends ArmorItem {
    private final String setKey;

    public LegendArmorItem(ModArmorMaterials mat, Type type, Properties props, String setKey) {
        super(mat, type, props);
        this.setKey = setKey;
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.greatone." + setKey + ".title").withStyle(ChatFormatting.GOLD));
        for (int i = 1; i <= 5; i++) {
            tips.add(Component.translatable("tooltip.greatone." + setKey + "." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
