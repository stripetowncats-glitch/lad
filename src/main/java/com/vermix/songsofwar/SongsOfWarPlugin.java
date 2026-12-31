package com.vermix.songsofwar;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class SongsOfWarPlugin extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {
    private NamespacedKey songKey;
    private NamespacedKey legendaryKey;
    private NamespacedKey weaponKey;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> selectedAbility = new ConcurrentHashMap<>();
    private boolean gameStarted;
    private final Random random = new Random();

    private enum Order {
        AGGRESSIUM("Aggressium", Material.REDSTONE, NamedTextColor.RED,
                new String[]{"Aggroblast", "Aggroquake", "Aggroshock"}),
        PROTISIUM("Protisium", Material.LAPIS_LAZULI, NamedTextColor.BLUE,
                new String[]{"Proteclone", "Protepoint", "Protebarrier"}),
        MOBILIUM("Mobilium", Material.FEATHER, NamedTextColor.AQUA,
                new String[]{"Mobiliflash", "Mobility Dash", "Hoverstep"}),
        SUPPORIUM("Supporium", Material.EMERALD, NamedTextColor.GREEN,
                new String[]{"Supporoheal", "Supporosword", "Supporoshield"});
        final String display; final Material icon; final NamedTextColor color; final String[] abilities;
        Order(String display, Material icon, NamedTextColor color, String[] abilities) {
            this.display = display; this.icon = icon; this.color = color; this.abilities = abilities;
        }
        static Order parse(String value) {
            String normalized = value.toUpperCase(Locale.ROOT).replace("_PRIME", "").replace("-PRIME", "");
            return Order.valueOf(normalized);
        }
    }

    @Override public void onEnable() {
        saveDefaultConfig();
        songKey = new NamespacedKey(this, "song_order");
        legendaryKey = new NamespacedKey(this, "legendary_song");
        weaponKey = new NamespacedKey(this, "ardoni_weapon");
        getServer().getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("songs")).setExecutor(this);
        Objects.requireNonNull(getCommand("songs")).setTabCompleter(this);
        gameStarted = getConfig().getBoolean("game-started", false);
        getLogger().info("SongsOfWar enabled. Game started: " + gameStarted);
    }

    @Override public void onDisable() {
        getConfig().set("game-started", gameStarted);
        saveConfig();
    }

    @EventHandler public void onJoin(org.bukkit.event.player.PlayerJoinEvent event) {
        if (gameStarted && !hasSong(event.getPlayer())) {
            giveRegularSong(event.getPlayer());
            event.getPlayer().sendMessage(Component.text("Your Song has been bestowed. Shift + right-click to select an ability; right-click to cast.", NamedTextColor.GOLD));
        }
    }

    @EventHandler public void onInteract(PlayerInteractEvent event) {
        if (!gameStarted) return;
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR && event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (!isSong(item)) return;
        event.setCancelled(true);
        Order order = readOrder(item);
        if (order == null) return;
        boolean prime = Boolean.TRUE.equals(item.getItemMeta().getPersistentDataContainer().get(legendaryKey, PersistentDataType.BOOLEAN));
        int count = order.abilities.length;
        if (player.isSneaking()) {
            int next = (selectedAbility.getOrDefault(player.getUniqueId(), 0) + 1) % count;
            selectedAbility.put(player.getUniqueId(), next);
            player.sendActionBar(Component.text("Selected: " + order.abilities[next], order.color));
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.4f);
            return;
        }
        int index = selectedAbility.getOrDefault(player.getUniqueId(), 0);
        cast(player, order, index, prime);
    }

    private void cast(Player p, Order order, int ability, boolean prime) {
        long now = System.currentTimeMillis();
        long until = cooldowns.getOrDefault(p.getUniqueId(), 0L);
        if (now < until) {
            p.sendActionBar(Component.text("Song recovering: " + ((until - now + 999) / 1000) + "s", NamedTextColor.GRAY));
            return;
        }
        int cd = prime ? 3 : 6;
        switch (order) {
            case AGGRESSIUM -> castAggressium(p, ability, prime);
            case PROTISIUM -> castProtisium(p, ability, prime);
            case MOBILIUM -> castMobilium(p, ability, prime);
            case SUPPORIUM -> castSupporium(p, ability, prime);
        }
        cooldowns.put(p.getUniqueId(), now + (long) cd * 1000L);
    }

    private void castAggressium(Player p, int ability, boolean prime) {
        switch (ability) {
            case 0 -> { // Aggroblast
                LivingEntity target = getTarget(p, 18);
                if (target == null) { p.sendMessage(Component.text("No target in sight.", NamedTextColor.GRAY)); return; }
                target.damage(prime ? 9 : 6, p);
                Vector push = target.getLocation().toVector().subtract(p.getLocation().toVector()).normalize().multiply(prime ? 2.0 : 1.2).setY(0.45);
                target.setVelocity(push);
                target.getWorld().spawnParticle(Particle.FLAME, target.getLocation().add(0, 1, 0), 24, .35, .45, .35, .04);
                p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1, .7f);
            }
            case 1 -> { // Aggroquake
                double radius = prime ? 7 : 4.5;
                for (Entity e : p.getNearbyEntities(radius, radius, radius)) if (e instanceof LivingEntity le && le != p) {
                    le.damage(prime ? 7 : 4, p);
                    Vector v = le.getLocation().toVector().subtract(p.getLocation().toVector()).normalize().multiply(1.25).setY(.5);
                    le.setVelocity(v);
                }
                p.getWorld().spawnParticle(Particle.BLOCK, p.getLocation(), 45, 2, .15, 2, Material.REDSTONE_BLOCK.createBlockData());
                p.getWorld().playSound(p.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, .8f, 1.4f);
            }
            default -> { // Aggroshock
                LivingEntity target = getTarget(p, 22);
                if (target == null) { p.sendMessage(Component.text("No target in sight.", NamedTextColor.GRAY)); return; }
                target.damage(prime ? 8 : 5, p);
                target.getWorld().strikeLightningEffect(target.getLocation());
                p.getWorld().playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, .5f, 1.8f);
            }
        }
    }

    private void castProtisium(Player p, int ability, boolean prime) {
        switch (ability) {
            case 0 -> { p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, prime ? 100 : 60, prime ? 3 : 1)); p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 30, .7, .8, .7, .02); }
            case 1 -> { p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, prime ? 240 : 120, prime ? 2 : 0)); p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, prime ? 100 : 60, 0)); p.getWorld().spawnParticle(Particle.BLOCK, p.getLocation().add(0, 1, 0), 55, 1, 1, 1, Material.BLUE_STAINED_GLASS.createBlockData()); }
            default -> { // Protective area around caster
                for (Entity e : p.getNearbyEntities(prime ? 8 : 5, prime ? 5 : 3, prime ? 8 : 5)) if (e instanceof Player ally && (ally == p || ally.getScoreboardTags().contains("songs_ally"))) {
                    ally.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, prime ? 160 : 80, 0));
                    ally.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, prime ? 160 : 80, 0));
                }
                p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, prime ? 160 : 80, 0));
                p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation(), 45, 2, 1, 2, .03);
            }
        }
        p.getWorld().playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, .8f, 1.5f);
    }

    private void castMobilium(Player p, int ability, boolean prime) {
        switch (ability) {
            case 0 -> { // blink forward, stopping before solid blocks
                Vector direction = p.getLocation().getDirection().normalize();
                Location destination = p.getLocation().clone();
                for (int i = 0; i < (prime ? 12 : 7); i++) {
                    Location test = destination.clone().add(direction);
                    if (!test.getBlock().isPassable() || !test.clone().add(0, 1, 0).getBlock().isPassable()) break;
                    destination = test;
                }
                p.teleport(destination);
                p.getWorld().spawnParticle(Particle.PORTAL, destination, 35, .5, .8, .5, .2);
            }
            case 1 -> { p.setVelocity(p.getLocation().getDirection().multiply(prime ? 2.2 : 1.5).setY(.35)); p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, prime ? 2 : 1)); }
            default -> { p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, prime ? 160 : 100, 0)); p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, prime ? 160 : 100, prime ? 2 : 1)); }
        }
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, .7f, 1.5f);
    }

    private void castSupporium(Player p, int ability, boolean prime) {
        switch (ability) {
            case 0 -> {
                Player target = getTargetPlayer(p, 12);
                if (target == null) target = p;
                double amount = prime ? 10 : 6;
                Attribute attr = Attribute.MAX_HEALTH;
                double max = Objects.requireNonNull(target.getAttribute(attr)).getValue();
                target.setHealth(Math.min(max, target.getHealth() + amount));
                target.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, target.getLocation().add(0, 1, 0), 22, .5, .6, .5, .02);
            }
            case 1 -> p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, prime ? 240 : 120, prime ? 1 : 0));
            default -> p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, prime ? 240 : 120, prime ? 2 : 0));
        }
        p.getWorld().playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, .8f, 1.3f);
    }

    private LivingEntity getTarget(Player p, double range) {
        for (Entity e : p.getNearbyEntities(range, range, range)) if (e instanceof LivingEntity le && le != p && p.hasLineOfSight(le)) {
            Vector to = le.getEyeLocation().toVector().subtract(p.getEyeLocation().toVector()).normalize();
            if (to.dot(p.getLocation().getDirection()) > .94) return le;
        }
        return null;
    }
    private Player getTargetPlayer(Player p, double range) {
        for (Entity e : p.getNearbyEntities(range, range, range)) if (e instanceof Player ally && p.hasLineOfSight(ally)) {
            Vector to = ally.getEyeLocation().toVector().subtract(p.getEyeLocation().toVector()).normalize();
            if (to.dot(p.getLocation().getDirection()) > .94) return ally;
        }
        return null;
    }

    private boolean hasSong(Player p) {
        for (ItemStack item : p.getInventory().getContents()) if (isSong(item)) return true;
        return false;
    }
    private boolean isSong(ItemStack item) { return item != null && item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(songKey, PersistentDataType.STRING); }
    private Order readOrder(ItemStack item) {
        try { return Order.valueOf(item.getItemMeta().getPersistentDataContainer().get(songKey, PersistentDataType.STRING)); }
        catch (Exception ignored) { return null; }
    }
    private ItemStack createSong(Order order, boolean prime) {
        ItemStack item = new ItemStack(prime ? Material.NETHER_STAR : Material.AMETHYST_SHARD);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text((prime ? "Prime Song of " : "Song of ") + order.display, order.color).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
        meta.lore(List.of(Component.text(prime ? "Legendary • Prime Song" : "Regular Ardoni Song", NamedTextColor.GRAY),
                Component.text("Shift + Right-click: change ability", NamedTextColor.YELLOW),
                Component.text("Right-click: cast selected ability", NamedTextColor.YELLOW),
                Component.text("Abilities: " + String.join(", ", order.abilities), NamedTextColor.DARK_GRAY)));
        meta.getPersistentDataContainer().set(songKey, PersistentDataType.STRING, order.name());
        meta.getPersistentDataContainer().set(legendaryKey, PersistentDataType.BOOLEAN, prime);
        item.setItemMeta(meta);
        return item;
    }
    private ItemStack createWeapon(String kind) {
        Material material = kind.equalsIgnoreCase("staff") ? Material.BLAZE_ROD : Material.IRON_SWORD;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(kind.equalsIgnoreCase("staff") ? "Ardoni Song Staff" : "Ardoni Sword", NamedTextColor.GOLD));
        meta.lore(List.of(Component.text("A weapon used to channel Song power.", NamedTextColor.GRAY)));
        meta.getPersistentDataContainer().set(weaponKey, PersistentDataType.STRING, kind.toLowerCase(Locale.ROOT));
        item.setItemMeta(meta);
        return item;
    }
    private void giveRegularSong(Player p) {
        Order order = Order.values()[random.nextInt(Order.values().length)];
        p.getInventory().addItem(createSong(order, false));
        p.getInventory().addItem(createWeapon("sword"));
        p.sendMessage(Component.text("You received the " + order.display + " Song!", order.color));
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) { sender.sendMessage(Component.text("/songs <start|stop|give|givelegendary|weapon|list|reload>", NamedTextColor.YELLOW)); return true; }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("start")) {
            if (!admin(sender)) return true;
            if (gameStarted) { sender.sendMessage(Component.text("The game is already started.", NamedTextColor.YELLOW)); return true; }
            gameStarted = true;
            for (Player p : Bukkit.getOnlinePlayers()) if (!hasSong(p)) giveRegularSong(p);
            saveState(); sender.sendMessage(Component.text("Songs of War has started! Online players received a regular Song if they didn't already have one.", NamedTextColor.GREEN)); return true;
        }
        if (sub.equals("stop")) { if (!admin(sender)) return true; gameStarted = false; saveState(); sender.sendMessage(Component.text("Songs are disabled until /songs start.", NamedTextColor.RED)); return true; }
        if (sub.equals("give") || sub.equals("givelegendary")) {
            if (!admin(sender)) return true;
            if (args.length < 3) { sender.sendMessage(Component.text("Usage: /songs " + sub + " <player> <aggressium|protisium|mobilium|supporium>", NamedTextColor.YELLOW)); return true; }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) { sender.sendMessage(Component.text("Player not found or offline.", NamedTextColor.RED)); return true; }
            boolean prime = sub.equals("givelegendary") || (args.length > 3 && args[3].equalsIgnoreCase("legendary"));
            String orderArg = args[2];
            if (orderArg.toLowerCase(Locale.ROOT).endsWith("_prime") || orderArg.toLowerCase(Locale.ROOT).endsWith("-prime")) prime = true;
            try {
                Order order = Order.parse(orderArg);
                target.getInventory().addItem(createSong(order, prime));
                sender.sendMessage(Component.text((prime ? "Legendary Prime Song" : "Song") + " of " + order.display + " given to " + target.getName() + ".", NamedTextColor.GREEN));
                target.sendMessage(Component.text("You received " + (prime ? "a legendary Prime Song of " : "a Song of ") + order.display + "!", order.color));
            } catch (IllegalArgumentException ex) { sender.sendMessage(Component.text("Unknown Song order. Use /songs list.", NamedTextColor.RED)); }
            return true;
        }
        if (sub.equals("weapon")) {
            if (!admin(sender)) return true;
            if (args.length < 3) { sender.sendMessage(Component.text("Usage: /songs weapon <player> <sword|staff>", NamedTextColor.YELLOW)); return true; }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) { sender.sendMessage(Component.text("Player not found or offline.", NamedTextColor.RED)); return true; }
            if (!args[2].equalsIgnoreCase("sword") && !args[2].equalsIgnoreCase("staff")) { sender.sendMessage(Component.text("Choose sword or staff.", NamedTextColor.RED)); return true; }
            target.getInventory().addItem(createWeapon(args[2])); sender.sendMessage(Component.text("Weapon given to " + target.getName() + ".", NamedTextColor.GREEN)); return true;
        }
        if (sub.equals("list")) { sender.sendMessage(Component.text("Song orders: aggressium, protisium, mobilium, supporium. Add _prime for legendary versions.", NamedTextColor.AQUA)); return true; }
        if (sub.equals("reload")) { if (!admin(sender)) return true; reloadConfig(); gameStarted = getConfig().getBoolean("game-started", gameStarted); sender.sendMessage(Component.text("SongsOfWar config reloaded.", NamedTextColor.GREEN)); return true; }
        sender.sendMessage(Component.text("Unknown subcommand. Use /songs.", NamedTextColor.RED)); return true;
    }
    private boolean admin(CommandSender sender) { if (sender.hasPermission("songsofwar.admin")) return true; sender.sendMessage(Component.text("You don't have permission.", NamedTextColor.RED)); return false; }
    private void saveState() { getConfig().set("game-started", gameStarted); saveConfig(); }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("start", "stop", "give", "givelegendary", "weapon", "list", "reload");
        if (args.length == 2 && List.of("give", "givelegendary", "weapon").contains(args[0].toLowerCase(Locale.ROOT))) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        if (args.length == 3 && List.of("give", "givelegendary").contains(args[0].toLowerCase(Locale.ROOT))) return List.of("aggressium", "protisium", "mobilium", "supporium", "aggressium_prime", "protisium_prime", "mobilium_prime", "supporium_prime");
        if (args.length == 3 && args[0].equalsIgnoreCase("weapon")) return List.of("sword", "staff");
        return Collections.emptyList();
    }
}
