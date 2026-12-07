package com.greatone.forgotten.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** ธนูผู้ถูกเลือก: ยิง 3 ดอกพร้อมกัน ทะลุ 4 เป้าหมาย ดาเมจมหาศาล */
public class ChosenBowItem extends BowItem {
    public ChosenBowItem(Properties props) { super(props); }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow) {
        arrow.setBaseDamage(arrow.getBaseDamage() + 28.0);
        arrow.setCritArrow(true);
        arrow.setPierceLevel((byte) 4);
        arrow.setGlowingTag(true);
        return arrow;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
        boolean hadAmmo = living instanceof Player p0 && (p0.getAbilities().instabuild || !p0.getProjectile(stack).isEmpty());
        super.releaseUsing(stack, level, living, timeLeft);
        if (level.isClientSide || !hadAmmo || !(living instanceof Player p)) return;
        float power = getPowerForTime(getUseDuration(stack) - timeLeft);
        if (power < 0.3f) return;
        for (float off : new float[]{-7f, 7f}) {
            AbstractArrow a = customArrow(new Arrow(level, p));
            a.shootFromRotation(p, p.getXRot(), p.getYRot() + off, 0.0f, power * 3.0f, 1.0f);
            a.pickup = AbstractArrow.Pickup.DISALLOWED;
            level.addFreshEntity(a);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || !selected || !(entity instanceof LivingEntity le) || entity.tickCount % 20 != 0) return;
        Buffs.bow(le);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        for (int i = 1; i <= 5; i++) {
            tips.add(Component.translatable("tooltip.greatone.chosen_bow." + i)
                    .withStyle(i == 1 ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        }
    }
}
