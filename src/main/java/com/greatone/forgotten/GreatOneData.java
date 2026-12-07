package com.greatone.forgotten;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/** ข้อมูลระดับโลก: แกะมีตัวเดียวต่อโลก ต่อให้เล่นหลายคน */
public class GreatOneData extends SavedData {
    public boolean given = false;
    public UUID owner = null;
    public int kills = 0;
    public boolean bossSpawned = false;
    public boolean bossDefeated = false;
    public boolean futureRewarded = false;

    public static GreatOneData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(GreatOneData::load, GreatOneData::new, "greatone_data");
    }

    public static GreatOneData load(CompoundTag t) {
        GreatOneData d = new GreatOneData();
        d.given = t.getBoolean("given");
        if (t.hasUUID("owner")) d.owner = t.getUUID("owner");
        d.kills = t.getInt("kills");
        d.bossSpawned = t.getBoolean("bossSpawned");
        d.bossDefeated = t.getBoolean("bossDefeated");
        d.futureRewarded = t.getBoolean("futureRewarded");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("given", given);
        if (owner != null) t.putUUID("owner", owner);
        t.putInt("kills", kills);
        t.putBoolean("bossSpawned", bossSpawned);
        t.putBoolean("bossDefeated", bossDefeated);
        t.putBoolean("futureRewarded", futureRewarded);
        return t;
    }
}
