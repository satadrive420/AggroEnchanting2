package net.aggroculture.aggroEnchanting2;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowProperty;

public class EnchantPacketListener extends PacketListenerAbstract {

    // Enchanting table window property IDs (wiki.vg/Protocol):
    //   0, 1, 2  -> required level cost for rows 1, 2, 3  (left visible)
    //   3        -> xp seed                               (left alone)
    //   4, 5, 6  -> hint enchantment ID per row           (-1 = hidden)
    //   7, 8, 9  -> hint enchantment level per row        (0  = hidden)
    private static final int ENCHANT_ID_FIRST  = 4;
    private static final int ENCHANT_ID_LAST   = 6;
    private static final int ENCHANT_LVL_FIRST = 7;
    private static final int ENCHANT_LVL_LAST  = 9;

    private boolean hideEnchantPreview;

    public EnchantPacketListener(EnchantListener enchantListener, boolean hideEnchantPreview) {
        this.hideEnchantPreview = hideEnchantPreview;
    }

    public void reload(boolean hideEnchantPreview) {
        this.hideEnchantPreview = hideEnchantPreview;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (!hideEnchantPreview) return;
        if (event.getPacketType() != PacketType.Play.Server.WINDOW_PROPERTY) return;

        WrapperPlayServerWindowProperty packet = new WrapperPlayServerWindowProperty(event);
        int id = packet.getId();

        // Hide enchantment name hints — replace with -1 so the client shows
        // obfuscated "???" magic text instead of the real enchantment name.
        if (id >= ENCHANT_ID_FIRST && id <= ENCHANT_ID_LAST) {
            packet.setValue(-1);
            event.markForReEncode(true);
        // Hide enchantment level hints — 0 suppresses the level display.
        } else if (id >= ENCHANT_LVL_FIRST && id <= ENCHANT_LVL_LAST) {
            packet.setValue(0);
            event.markForReEncode(true);
        }
    }
}

