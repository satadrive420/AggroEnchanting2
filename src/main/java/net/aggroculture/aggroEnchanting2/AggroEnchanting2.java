package net.aggroculture.aggroEnchanting2;

import com.github.retrooper.packetevents.PacketEvents;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class AggroEnchanting2 extends JavaPlugin {

    private EnchantListener enchantListener;
    private EnchantPacketListener packetListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        enchantListener = new EnchantListener(
                getConfig().getBoolean("debug-logging", false),
                getConfig().getBoolean("free-lapis", true)
        );
        Bukkit.getPluginManager().registerEvents(enchantListener, this);

        packetListener = new EnchantPacketListener(enchantListener,
                getConfig().getBoolean("hide-enchant-preview", true));
        PacketEvents.getAPI().getEventManager().registerListener(packetListener);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        reloadConfig();
        enchantListener.reload(
                getConfig().getBoolean("debug-logging", false),
                getConfig().getBoolean("free-lapis", true)
        );
        packetListener.reload(getConfig().getBoolean("hide-enchant-preview", true));
        sender.sendMessage("AggroEnchanting2 config reloaded.");
        return true;
    }

    @Override
    public void onDisable() {
        PacketEvents.getAPI().getEventManager().unregisterAllListeners();
    }
}
