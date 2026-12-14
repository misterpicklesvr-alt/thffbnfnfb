package com.example.customabilities;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

public final class CustomAbilities extends JavaPlugin implements Listener {
    private final Random random = new Random();
    private final Map<UUID, Long> primaryCooldown = new HashMap<>();
    private final Map<UUID, Long> secondaryCooldown = new HashMap<>();

    private enum Power {
        EMBER("§c§lEMBER", "§cFire resistance", "§6Flame Burst", "§eBlazing Dash", 9, 7),
        FROST("§b§lFROST", "§bSlow falling", "§fGlacial Nova", "§bFrost Mend", 10, 12),
        STORM("§e§lSTORM", "§eSpeed", "§eThunderclap", "§fWind Surge", 10, 8),
        EARTH("§6§lEARTH", "§6Resistance", "§6Seismic Slam", "§aStonebound Leap", 12, 10),
        SHADOW("§5§lSHADOW", "§5Night vision", "§8Umbral Burst", "§5Shadowstep", 9, 8),
        OCEAN("§3§lOCEAN", "§3Water breathing", "§bTidal Wave", "§3Restorative Current", 10, 14),
        NATURE("§a§lNATURE", "§aRegeneration", "§2Thorn Ring", "§aNature's Grace", 12, 14),
        VOID("§8§lVOID", "§dJump boost", "§5Void Pulse", "§8Rift Step", 11, 9),
        LIGHT("§e§lLIGHT", "§eAbsorption", "§eSolar Flare", "§fRadiant Renewal", 10, 14),
        ARCANE("§d§lARCANE", "§dHaste", "§dArcane Bolt", "§5Arcane Shift", 8, 9);

        final String display, passive, first, second;
        final int firstCooldown, secondCooldown;
        Power(String display, String passive, String first, String second, int firstCooldown, int secondCooldown) {
            this.display = display; this.passive = passive; this.first = first; this.second = second;
            this.firstCooldown = firstCooldown; this.secondCooldown = secondCooldown;
        }
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("CustomAbilities enabled. Press F for ability 1; sneak + F for ability 2.");
        for (Player player : Bukkit.getOnlinePlayers()) {
            ensurePower(player);
            applyPassive(player);
        }
        new BukkitRunnable() {
            @Override public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (getPower(player) != null) applyPassive(player);
                }
            }
        }.runTaskTimer(this, 20L, 40L);
    }

    @Override
    public void onDisable() {
        saveConfig();
        primaryCooldown.clear();
        secondaryCooldown.clear();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (getPower(player) == null) {
            Power selected = Power.values()[random.nextInt(Power.values().length)];
            rollAnimation(player, selected);
        } else {
            showPower(player, getPower(player));
            applyPassive(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        primaryCooldown.remove(event.getPlayer().getUniqueId());
        secondaryCooldown.remove(event.getPlayer().getUniqueId());
    }

    private void rollAnimation(Player player, Power selected) {
        Power[] powers = Power.values();
        new BukkitRunnable() {
            int tick = 0;
            @Override public void run() {
                if (!player.isOnline()) { cancel(); return; }
                int index = random.nextInt(powers.length);
                Power shown = powers[index];
                player.sendTitle(shown.display, "§7Rolling your power...", 0, 3, 0);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.55f, 0.8f + (tick / 60f));
                player.getWorld().spawnParticle(Particle.ENCHANT, player.getLocation().add(0, 1.0, 0),
                        12, 0.45, 0.65, 0.45, 0.15);
                tick++;
                if (tick >= 28) {
                    cancel();
                    setPower(player, selected);
                    player.sendTitle(selected.display, "§fYour power has awakened!", 8, 65, 15);
                    player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.15f);
                    player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING,
                            player.getLocation().add(0, 1, 0), 45, 0.7, 0.8, 0.7, 0.2);
                    applyPassive(player);
                    showPower(player, selected);
                }
            }
        }.runTaskTimer(this, 0L, 3L);
    }

    private void ensurePower(Player player) {
        if (getPower(player) == null) {
            Power selected = Power.values()[random.nextInt(Power.values().length)];
            setPower(player, selected);
        }
    }

    private Power getPower(Player player) {
        String value = getConfig().getString("players." + player.getUniqueId());
        if (value == null) return null;
        try { return Power.valueOf(value); } catch (IllegalArgumentException ignored) { return null; }
    }

    private void setPower(Player player, Power power) {
        getConfig().set("players." + player.getUniqueId(), power.name());
        saveConfig();
    }

    private void showPower(Player player, Power power) {
        player.sendMessage("§8[§dAbilities§8] §fYour power: " + power.display);
        player.sendMessage("§7Passive: " + power.passive);
        player.sendMessage("§7F: " + power.first + " §8| §7Sneak + F: " + power.second);
    }

    private void applyPassive(Player player) {
        Power p = getPower(player);
        if (p == null) return;
        switch (p) {
            case EMBER -> effect(player, PotionEffectType.FIRE_RESISTANCE, 100, 0);
            case FROST -> effect(player, PotionEffectType.SLOW_FALLING, 100, 0);
            case STORM -> effect(player, PotionEffectType.SPEED, 100, 0);
            case EARTH -> effect(player, PotionEffectType.RESISTANCE, 100, 0);
            case SHADOW -> effect(player, PotionEffectType.NIGHT_VISION, 260, 0);
            case OCEAN -> effect(player, PotionEffectType.WATER_BREATHING, 100, 0);
            case NATURE -> effect(player, PotionEffectType.REGENERATION, 100, 0);
            case VOID -> effect(player, PotionEffectType.JUMP_BOOST, 100, 0);
            case LIGHT -> effect(player, PotionEffectType.ABSORPTION, 100, 0);
            case ARCANE -> effect(player, PotionEffectType.HASTE, 100, 0);
        }
    }

    private void effect(Player player, PotionEffectType type, int duration, int amplifier) {
        player.addPotionEffect(new PotionEffect(type, duration, amplifier, true, false, true));
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        Power p = getPower(player);
        if (p == null) return;
        event.setCancelled(true);
        if (player.isSneaking()) activateSecond(player, p);
        else activateFirst(player, p);
    }

    private boolean ready(Player player, boolean second, int seconds) {
        Map<UUID, Long> map = second ? secondaryCooldown : primaryCooldown;
        long now = System.currentTimeMillis();
        long end = map.getOrDefault(player.getUniqueId(), 0L);
        if (now < end) {
            player.sendActionBar("§cAbility cooldown: §f" + Math.max(1, (end - now + 999) / 1000) + "s");
            return false;
        }
        map.put(player.getUniqueId(), now + seconds * 1000L);
        return true;
    }

    private void activateFirst(Player player, Power p) {
        if (!ready(player, false, p.firstCooldown)) return;
        Location at = player.getLocation();
        World world = player.getWorld();
        switch (p) {
            case EMBER -> {
                world.spawnParticle(Particle.FLAME, at, 90, 2.8, 1.0, 2.8, 0.08);
                world.playSound(at, Sound.ENTITY_BLAZE_SHOOT, 1, 0.8f);
                damageNearby(player, 5.0, 6.0, 0.7);
                igniteNearby(player, 5.0, 3);
            }
            case FROST -> {
                world.spawnParticle(Particle.SNOWFLAKE, at, 110, 4, 1.2, 4, 0.04);
                world.playSound(at, Sound.BLOCK_GLASS_BREAK, 1, 0.7f);
                damageNearby(player, 5.0, 5.0, 0.0);
                slowNearby(player, 5.0, 80, 1);
            }
            case STORM -> {
                world.spawnParticle(Particle.ELECTRIC_SPARK, at, 100, 4, 1.5, 4, 0.12);
                world.playSound(at, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.7f, 1.5f);
                damageNearby(player, 5.5, 7.0, 0.0);
            }
            case EARTH -> {
                world.spawnParticle(Particle.BLOCK, at, 100, 3.5, 0.3, 3.5, 0.2,
                        Material.DIRT.createBlockData());
                world.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 0.65f);
                damageNearby(player, 5.0, 7.0, 0.0);
                slowNearby(player, 5.0, 50, 0);
            }
            case SHADOW -> {
                world.spawnParticle(Particle.SMOKE, at, 100, 3.5, 1, 3.5, 0.05);
                world.playSound(at, Sound.ENTITY_ENDERMAN_STARE, 0.8f, 0.7f);
                damageNearby(player, 4.5, 6.0, 0.0);
                slowNearby(player, 4.5, 50, 1);
            }
            case OCEAN -> {
                world.spawnParticle(Particle.SPLASH, at, 120, 4, 1.2, 4, 0.2);
                world.playSound(at, Sound.ITEM_TRIDENT_RIPTIDE_1, 0.8f, 0.8f);
                damageNearby(player, 5.0, 5.0, 0.0);
                slowNearby(player, 5.0, 60, 0);
            }
            case NATURE -> {
                world.spawnParticle(Particle.HAPPY_VILLAGER, at, 80, 4, 1.2, 4, 0.1);
                world.playSound(at, Sound.BLOCK_AZALEA_LEAVES_HIT, 1, 0.8f);
                damageNearby(player, 5.0, 5.0, 0.0);
                slowNearby(player, 5.0, 60, 1);
            }
            case VOID -> {
                world.spawnParticle(Particle.PORTAL, at, 130, 3.5, 1.2, 3.5, 0.8);
                world.playSound(at, Sound.BLOCK_BEACON_DEACTIVATE, 1, 0.7f);
                damageNearby(player, 5.0, 6.0, 0.0);
            }
            case LIGHT -> {
                world.spawnParticle(Particle.END_ROD, at, 100, 4, 1.2, 4, 0.08);
                world.playSound(at, Sound.BLOCK_BEACON_POWER_SELECT, 1, 1.4f);
                damageNearby(player, 5.0, 6.0, 0.0);
                slowNearby(player, 5.0, 40, 0);
            }
            case ARCANE -> {
                LivingEntity target = nearestTarget(player, 16);
                if (target == null) {
                    player.sendActionBar("§7No target in range.");
                    primaryCooldown.remove(player.getUniqueId());
                    return;
                }
                target.damage(8.0, player);
                target.getWorld().spawnParticle(Particle.ENCHANT, target.getLocation().add(0, 1, 0),
                        45, 0.5, 0.7, 0.5, 0.3);
                world.playSound(at, Sound.ENTITY_EVOKER_CAST_SPELL, 1, 1.2f);
            }
        }
        player.sendActionBar("§d" + strip(p.first) + " §7used!");
    }

    private void activateSecond(Player player, Power p) {
        if (!ready(player, true, p.secondCooldown)) return;
        Location at = player.getLocation();
        World world = player.getWorld();
        switch (p) {
            case EMBER -> {
                player.setVelocity(player.getLocation().getDirection().multiply(1.45).setY(0.65));
                world.spawnParticle(Particle.FLAME, at, 45, 0.5, 0.5, 0.5, 0.08);
                world.playSound(at, Sound.ENTITY_BLAZE_SHOOT, 0.8f, 1.4f);
            }
            case FROST -> {
                heal(player, 7.0);
                effect(player, PotionEffectType.SPEED, 100, 1);
                world.spawnParticle(Particle.SNOWFLAKE, at, 55, 1, 1, 1, 0.08);
                world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.5f);
            }
            case STORM -> {
                player.setVelocity(player.getLocation().getDirection().multiply(1.8).setY(0.55));
                world.spawnParticle(Particle.CLOUD, at, 40, 0.5, 0.3, 0.5, 0.08);
                world.playSound(at, Sound.ENTITY_PHANTOM_FLAP, 1, 1.4f);
            }
            case EARTH -> {
                player.setVelocity(new Vector(0, 1.15, 0).add(player.getLocation().getDirection().multiply(0.55)));
                effect(player, PotionEffectType.RESISTANCE, 80, 1);
                world.spawnParticle(Particle.BLOCK, at, 45, 0.7, 0.3, 0.7, 0.15,
                        Material.COBBLESTONE.createBlockData());
            }
            case SHADOW -> {
                Location destination = safeBlink(player, 7);
                if (destination == null) { secondaryCooldown.remove(player.getUniqueId()); return; }
                player.teleport(destination);
                player.setFallDistance(0);
                world.spawnParticle(Particle.SMOKE, at, 35, 0.5, 0.7, 0.5, 0.05);
                player.getWorld().spawnParticle(Particle.PORTAL, destination, 35, 0.5, 0.7, 0.5, 0.2);
                world.playSound(at, Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.3f);
            }
            case OCEAN -> {
                heal(player, 6.0);
                effect(player, PotionEffectType.REGENERATION, 100, 1);
                world.spawnParticle(Particle.BUBBLE, at, 55, 0.8, 0.8, 0.8, 0.05);
                world.playSound(at, Sound.ITEM_BUCKET_EMPTY, 0.8f, 1.4f);
            }
            case NATURE -> {
                heal(player, 8.0);
                effect(player, PotionEffectType.ABSORPTION, 160, 0);
                world.spawnParticle(Particle.HAPPY_VILLAGER, at, 50, 0.8, 0.8, 0.8, 0.1);
                world.playSound(at, Sound.BLOCK_CHERRY_LEAVES_PLACE, 1, 1.1f);
            }
            case VOID -> {
                Location destination = safeBlink(player, 9);
                if (destination == null) { secondaryCooldown.remove(player.getUniqueId()); return; }
                player.teleport(destination);
                player.setFallDistance(0);
                effect(player, PotionEffectType.SLOW_FALLING, 100, 0);
                world.spawnParticle(Particle.PORTAL, at, 40, 0.5, 0.7, 0.5, 0.2);
                player.getWorld().spawnParticle(Particle.PORTAL, destination, 40, 0.5, 0.7, 0.5, 0.2);
                world.playSound(at, Sound.ENTITY_ENDERMAN_TELEPORT, 1, 0.8f);
            }
            case LIGHT -> {
                heal(player, 7.0);
                effect(player, PotionEffectType.ABSORPTION, 240, 1);
                world.spawnParticle(Particle.END_ROD, at, 60, 0.8, 1, 0.8, 0.08);
                world.playSound(at, Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.3f);
            }
            case ARCANE -> {
                Location destination = safeBlink(player, 6);
                if (destination == null) { secondaryCooldown.remove(player.getUniqueId()); return; }
                player.teleport(destination);
                player.setFallDistance(0);
                effect(player, PotionEffectType.SPEED, 80, 1);
                world.spawnParticle(Particle.ENCHANT, at, 35, 0.5, 0.5, 0.5, 0.2);
                player.getWorld().spawnParticle(Particle.ENCHANT, destination, 35, 0.5, 0.5, 0.5, 0.2);
                world.playSound(at, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.8f, 1.2f);
            }
        }
        player.sendActionBar("§d" + strip(p.second) + " §7used!");
    }

    private void heal(Player player, double amount) {
        double max = 20.0;
        if (player.getAttribute(Attribute.MAX_HEALTH) != null)
            max = player.getAttribute(Attribute.MAX_HEALTH).getValue();
        player.setHealth(Math.min(max, player.getHealth() + amount));
    }

    private void damageNearby(Player player, double radius, double damage, double knockback) {
        for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
            if (!(entity instanceof LivingEntity target) || entity == player || target instanceof ArmorStand) continue;
            if (target instanceof Player other && (other.equals(player) || other.getGameMode() == GameMode.SPECTATOR)) continue;
            target.damage(damage, player);
            if (knockback > 0) {
                Vector push = target.getLocation().toVector().subtract(player.getLocation().toVector()).normalize()
                        .multiply(knockback).setY(0.25);
                target.setVelocity(push);
            }
        }
    }

    private void igniteNearby(Player player, double radius, int seconds) {
        for (Entity entity : player.getNearbyEntities(radius, radius, radius))
            if (entity instanceof LivingEntity target && !(target instanceof Player))
                target.setFireTicks(seconds * 20);
    }

    private void slowNearby(Player player, double radius, int ticks, int amplifier) {
        for (Entity entity : player.getNearbyEntities(radius, radius, radius))
            if (entity instanceof LivingEntity target && entity != player)
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ticks, amplifier, true, true, true));
    }

    private LivingEntity nearestTarget(Player player, double range) {
        return player.getNearbyEntities(range, range, range).stream()
                .filter(e -> e instanceof LivingEntity && e != player && !(e instanceof ArmorStand))
                .map(e -> (LivingEntity) e)
                .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(player.getLocation())))
                .orElse(null);
    }

    private Location safeBlink(Player player, double distance) {
        Location origin = player.getLocation();
        Vector direction = origin.getDirection().normalize();
        for (double d = distance; d >= 2; d -= 0.5) {
            Location candidate = origin.clone().add(direction.clone().multiply(d));
            candidate.setYaw(origin.getYaw());
            candidate.setPitch(origin.getPitch());
            Location feet = candidate.clone();
            feet.setY(player.getWorld().getHighestBlockYAt(candidate) + 1);
            if (feet.getBlock().isPassable() && feet.clone().add(0, 1, 0).getBlock().isPassable()
                    && feet.clone().subtract(0, 1, 0).getBlock().getType().isSolid()) return feet;
        }
        return null;
    }

    private String strip(String text) {
        return ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', text));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reroll")) {
            if (!sender.hasPermission("customabilities.admin")) {
                sender.sendMessage("§cYou don't have permission.");
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Run this command in-game.");
                return true;
            }
            Power selected = Power.values()[random.nextInt(Power.values().length)];
            rollAnimation(player, selected);
            sender.sendMessage("§aRolling a new ability...");
            return true;
        }
        if (sender instanceof Player player) {
            Power p = getPower(player);
            if (p == null) {
                sender.sendMessage("§cYour ability is still rolling. Try again in a moment.");
                return true;
            }
            showPower(player, p);
        } else {
            sender.sendMessage("CustomAbilities is running.");
        }
        return true;
    }
}
