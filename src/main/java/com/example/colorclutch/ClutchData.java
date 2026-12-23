package com.example.colorclutch;

import com.mojang.serialization.Codec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** UUID игроков, для которых автостарт уже был. Хранится в мире. */
public class ClutchData extends SavedData {
    private final Set<UUID> joined = new HashSet<>();

    private static final Codec<ClutchData> CODEC = UUIDUtil.CODEC.listOf()
            .<ClutchData>xmap(ClutchData::new, data -> new ArrayList<>(data.joined))
            .fieldOf("joined").codec();

    private static final SavedDataType<ClutchData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(ColorClutch.MODID, "first_join"),
            ClutchData::new,
            CODEC);

    public ClutchData() {}

    private ClutchData(Collection<UUID> ids) {
        joined.addAll(ids);
    }

    public static ClutchData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    /** true только при первом вызове для этого игрока. */
    public boolean markJoined(UUID id) {
        boolean added = joined.add(id);
        if (added) setDirty();
        return added;
    }

    public void reset(UUID id) {
        if (joined.remove(id)) setDirty();
    }
}
