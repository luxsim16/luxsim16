package de.luxsim.nexosSMPDe.feature.security;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.moderation.service.BanService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class XrayDetectorListener implements Listener {

    private static final Set<Material> TRACKED_ORES = EnumSet.of(
            Material.COAL_ORE, Material.DEEPSLATE_COAL_ORE,
            Material.IRON_ORE, Material.DEEPSLATE_IRON_ORE,
            Material.COPPER_ORE, Material.DEEPSLATE_COPPER_ORE,
            Material.GOLD_ORE, Material.DEEPSLATE_GOLD_ORE,
            Material.REDSTONE_ORE, Material.DEEPSLATE_REDSTONE_ORE,
            Material.LAPIS_ORE, Material.DEEPSLATE_LAPIS_ORE,
            Material.DIAMOND_ORE, Material.DEEPSLATE_DIAMOND_ORE,
            Material.EMERALD_ORE, Material.DEEPSLATE_EMERALD_ORE
    );

    private static final Set<Material> RAW_ORE_ITEMS = EnumSet.of(
            Material.RAW_IRON, Material.RAW_GOLD, Material.RAW_COPPER,
            Material.DIAMOND, Material.EMERALD, Material.LAPIS_LAZULI,
            Material.REDSTONE, Material.COAL, Material.QUARTZ,
            Material.GOLD_NUGGET, Material.ANCIENT_DEBRIS
    );

    private static final BlockFace[] CARDINAL_FACES = {
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN
    };

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;
    private final BanService banService;

    private final Map<UUID, Deque<Long>> oreMinedTimestamps = new HashMap<>();
    private final Map<UUID, Long> lastHighNotify = new HashMap<>();
    private final Map<UUID, Integer> fakeOreMinedCount = new HashMap<>();
    private final Map<Location, FakeOreData> fakeOres = new HashMap<>();
    private final Map<UUID, FakeVeinState> fakeVeins = new HashMap<>();

    public XrayDetectorListener(NexosSMPDe plugin, PluginSettings settings, MessageService messages, BanService banService) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.banService = banService;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!settings.isXrayDetectorEnabled()) {
            return;
        }

        Player player = event.getPlayer();
        Block block = event.getBlock();
        Location location = block.getLocation();

        FakeOreData fake = fakeOres.remove(location);
        if (fake != null) {
            fake.revertTask().cancel();
            event.setDropItems(false);
            handleFakeOreBlockMined(player, fake);
            restoreFakeOreLater(fake.originalMaterial(), location);
            return;
        }

        Material type = block.getType();
        if (TRACKED_ORES.contains(type)) {
            registerRealOreMine(player);
            return;
        }

        if (!settings.isXrayFakeOreEnabled() || !isNaturalReplacementTarget(type)) {
            return;
        }

        if (settings.xrayFakeOreMaxActiveVeins() > 0
                && fakeVeins.size() >= settings.xrayFakeOreMaxActiveVeins()) {
            return;
        }

        if (settings.xrayFakeOreMaxNearbyVeins() > 0
                && countNearbyVeins(player.getLocation()) >= settings.xrayFakeOreMaxNearbyVeins()) {
            return;
        }

        if (ThreadLocalRandom.current().nextDouble() > settings.xrayFakeOreChance()) {
            return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> spawnVisibleFakeVein(player, location, type));
    }

    private void registerRealOreMine(Player player) {
        long now = System.currentTimeMillis();
        UUID uuid = player.getUniqueId();
        Deque<Long> deque = oreMinedTimestamps.computeIfAbsent(uuid, ignored -> new ArrayDeque<>());
        deque.addLast(now);

        long window = settings.xrayOreWindowMillis();
        while (!deque.isEmpty() && now - deque.peekFirst() > window) {
            deque.removeFirst();
        }

        if (deque.size() < settings.xrayOreThreshold()) {
            return;
        }

        long last = lastHighNotify.getOrDefault(uuid, 0L);
        if (now - last < settings.xrayNotifyCooldownMillis()) {
            return;
        }
        lastHighNotify.put(uuid, now);

        notifyStaff(messages.withPrefix("security.xray.high-ore-rate", settings)
                .replace("%player%", player.getName())
                .replace("%count%", String.valueOf(deque.size())));
    }

    private int countNearbyVeins(Location playerLocation) {
        int maxDistance = settings.xrayFakeOreMaxDistance();
        double maxDistanceSquared = (double) maxDistance * maxDistance;
        int count = 0;
        for (FakeVeinState vein : fakeVeins.values()) {
            if (vein.origin().getWorld() == null || !vein.origin().getWorld().equals(playerLocation.getWorld())) {
                continue;
            }
            if (vein.origin().distanceSquared(playerLocation) <= maxDistanceSquared) {
                count++;
            }
        }
        return count;
    }

    private void spawnVisibleFakeVein(Player player, Location brokenLocation, Material baseMaterial) {
        Material fakeOre = chooseFakeOre(baseMaterial, brokenLocation.getWorld());
        if (fakeOre == null) {
            return;
        }

        List<Block> candidates = collectVisibleCandidates(player.getLocation(), brokenLocation, baseMaterial);
        if (candidates.isEmpty()) {
            return;
        }

        int targetSize = ThreadLocalRandom.current().nextInt(
                settings.xrayFakeOreMinVeinSize(),
                settings.xrayFakeOreMaxVeinSize() + 1
        );

        List<Block> selected = buildVein(candidates, baseMaterial, targetSize);
        if (selected.isEmpty()) {
            return;
        }

        UUID veinId = UUID.randomUUID();
        fakeVeins.put(veinId, new FakeVeinState(selected.getFirst().getLocation(), selected.size(), 0, selected.size()));

        for (Block candidate : selected) {
            placeFakeOre(candidate, fakeOre, veinId);
        }
    }

    private List<Block> collectVisibleCandidates(Location playerLocation, Location brokenLocation, Material baseMaterial) {
        List<Block> candidates = new ArrayList<>();
        World world = brokenLocation.getWorld();
        if (world == null) {
            return candidates;
        }

        int minDistanceSquared = settings.xrayFakeOreMinDistance() * settings.xrayFakeOreMinDistance();
        int maxDistance = settings.xrayFakeOreMaxDistance();
        double maxDistanceSquared = (double) maxDistance * maxDistance;

        for (int dx = -maxDistance; dx <= maxDistance; dx++) {
            for (int dy = -maxDistance; dy <= maxDistance; dy++) {
                for (int dz = -maxDistance; dz <= maxDistance; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }

                    Block candidate = world.getBlockAt(
                            brokenLocation.getBlockX() + dx,
                            brokenLocation.getBlockY() + dy,
                            brokenLocation.getBlockZ() + dz
                    );

                    if (!isCandidateInDistance(playerLocation, candidate, minDistanceSquared, maxDistanceSquared)) {
                        continue;
                    }
                    if (!isValidVeinBlock(candidate, baseMaterial)) {
                        continue;
                    }
                    if (!isExposedToAir(candidate) || !hasEnoughWallSupport(candidate, baseMaterial)) {
                        continue;
                    }
                    if (countConnectedBaseBlocks(candidate, baseMaterial, 10) < 4) {
                        continue;
                    }

                    candidates.add(candidate);
                }
            }
        }

        return candidates;
    }

    private boolean isCandidateInDistance(Location playerLocation, Block candidate, int minDistanceSquared, double maxDistanceSquared) {
        Location candidateCenter = candidate.getLocation().add(0.5D, 0.5D, 0.5D);
        double distanceSquared = candidateCenter.distanceSquared(playerLocation);
        return distanceSquared >= minDistanceSquared && distanceSquared <= maxDistanceSquared;
    }

    private boolean hasEnoughWallSupport(Block block, Material baseMaterial) {
        int sameBaseNeighbors = 0;
        for (BlockFace face : CARDINAL_FACES) {
            if (block.getRelative(face).getType() == baseMaterial) {
                sameBaseNeighbors++;
            }
        }
        return sameBaseNeighbors >= 3;
    }

    private int countConnectedBaseBlocks(Block origin, Material baseMaterial, int limit) {
        int count = 0;
        Deque<Block> queue = new ArrayDeque<>();
        Set<Location> visited = new HashSet<>();
        queue.add(origin);
        visited.add(origin.getLocation());

        while (!queue.isEmpty() && count < limit) {
            Block current = queue.removeFirst();
            if (current.getType() != baseMaterial) {
                continue;
            }

            count++;
            for (BlockFace face : CARDINAL_FACES) {
                Block next = current.getRelative(face);
                if (visited.add(next.getLocation()) && next.getType() == baseMaterial) {
                    queue.addLast(next);
                }
            }
        }

        return count;
    }

    private List<Block> buildVein(List<Block> candidates, Material baseMaterial, int targetSize) {
        List<Block> selected = new ArrayList<>();
        Set<Location> visited = new HashSet<>();
        Block seed = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        selected.add(seed);
        visited.add(seed.getLocation());

        int cursor = 0;
        while (cursor < selected.size() && selected.size() < targetSize) {
            Block current = selected.get(cursor++);
            List<Block> neighbors = collectAdjacentCandidates(current, baseMaterial, visited);
            while (!neighbors.isEmpty() && selected.size() < targetSize) {
                Block next = neighbors.remove(ThreadLocalRandom.current().nextInt(neighbors.size()));
                selected.add(next);
                visited.add(next.getLocation());
            }
        }

        return selected;
    }

    private List<Block> collectAdjacentCandidates(Block origin, Material baseMaterial, Set<Location> visited) {
        List<Block> candidates = new ArrayList<>();
        for (BlockFace face : CARDINAL_FACES) {
            Block next = origin.getRelative(face);
            if (visited.contains(next.getLocation())) {
                continue;
            }
            if (!isValidVeinBlock(next, baseMaterial)) {
                continue;
            }
            if (!isExposedToAir(next) || !hasEnoughWallSupport(next, baseMaterial)) {
                continue;
            }
            candidates.add(next);
        }
        return candidates;
    }

    private boolean isValidVeinBlock(Block block, Material baseMaterial) {
        return block.getType() == baseMaterial && !fakeOres.containsKey(block.getLocation());
    }

    private boolean isExposedToAir(Block block) {
        for (BlockFace face : CARDINAL_FACES) {
            if (block.getRelative(face).getType().isAir()) {
                return true;
            }
        }
        return false;
    }

    private void placeFakeOre(Block block, Material fakeOre, UUID veinId) {
        Location location = block.getLocation();
        Material originalMaterial = block.getType();

        block.setType(fakeOre, false);
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> revertFakeOre(location), settings.xrayFakeOreRevertTicks());

        fakeOres.put(location, new FakeOreData(originalMaterial, fakeOre, task, veinId));
    }

    private void revertFakeOre(Location location) {
        FakeOreData data = fakeOres.remove(location);
        if (data == null) {
            return;
        }

        Block block = location.getBlock();
        if (block.getType() == data.fakeMaterial()) {
            block.setType(data.originalMaterial(), false);
        }

        markVeinBlockExpired(data.veinId());
    }

    private void markVeinBlockExpired(UUID veinId) {
        FakeVeinState state = fakeVeins.get(veinId);
        if (state == null) {
            return;
        }

        FakeVeinState updated = state.withRemaining(state.remainingBlocks() - 1);
        if (updated.remainingBlocks() <= 0) {
            fakeVeins.remove(veinId);
        } else {
            fakeVeins.put(veinId, updated);
        }
    }

    private Material chooseFakeOre(Material baseMaterial, World world) {
        World.Environment environment = world == null ? World.Environment.NORMAL : world.getEnvironment();

        if (environment == World.Environment.NETHER || environment == World.Environment.THE_END) {
            Material[] special = {Material.ANCIENT_DEBRIS, Material.NETHER_QUARTZ_ORE};
            return special[ThreadLocalRandom.current().nextInt(special.length)];
        }

        Material[] stonePool = {
                Material.DIAMOND_ORE,
                Material.EMERALD_ORE,
                Material.GOLD_ORE,
                Material.REDSTONE_ORE,
                Material.LAPIS_ORE,
                Material.IRON_ORE
        };
        Material[] deepslatePool = {
                Material.DEEPSLATE_DIAMOND_ORE,
                Material.DEEPSLATE_EMERALD_ORE,
                Material.DEEPSLATE_GOLD_ORE,
                Material.DEEPSLATE_REDSTONE_ORE,
                Material.DEEPSLATE_LAPIS_ORE,
                Material.DEEPSLATE_IRON_ORE
        };

        Material[] pool = baseMaterial == Material.DEEPSLATE ? deepslatePool : stonePool;
        return pool[ThreadLocalRandom.current().nextInt(pool.length)];
    }

    private void handleFakeOreBlockMined(Player player, FakeOreData fake) {
        FakeVeinState state = fakeVeins.get(fake.veinId());
        if (state == null) {
            return;
        }

        FakeVeinState updated = state.withProgress(state.minedBlocks() + 1, state.remainingBlocks() - 1);
        if (updated.remainingBlocks() <= 0) {
            fakeVeins.remove(fake.veinId());
            if (updated.minedBlocks() >= updated.totalBlocks()) {
                handleCompletedFakeVein(player);
            }
        } else {
            fakeVeins.put(fake.veinId(), updated);
        }
    }

    private void handleCompletedFakeVein(Player player) {
        UUID uuid = player.getUniqueId();
        int count = fakeOreMinedCount.merge(uuid, 1, Integer::sum);

        notifyStaff(messages.withPrefix("security.xray.fake-ore-mined", settings)
                .replace("%player%", player.getName())
                .replace("%count%", String.valueOf(count)));

        if (count < settings.xrayFakeOreBanThreshold()) {
            return;
        }

        clearRawOreInventory(player);
        long until = System.currentTimeMillis() + (7L * 24L * 60L * 60L * 1000L);
        banService.applyBan(player.getUniqueId(), player.getName(), "Xray (Fake-Erz Trigger)", "Xray-Detector", until);
        fakeOreMinedCount.remove(uuid);
    }

    private void restoreFakeOreLater(Material originalMaterial, Location location) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            Block block = location.getBlock();
            if (block.getType().isAir()) {
                block.setType(originalMaterial, false);
            }
        });
    }

    private void clearRawOreInventory(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item == null) {
                continue;
            }
            if (RAW_ORE_ITEMS.contains(item.getType())) {
                contents[i] = null;
            }
        }
        player.getInventory().setContents(contents);
    }

    private void notifyStaff(String message) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission(settings.xrayNotifyPermission())) {
                online.sendMessage(message);
            }
        }
        plugin.getLogger().warning(message);
    }

    private boolean isNaturalReplacementTarget(Material material) {
        return material == Material.STONE
                || material == Material.DEEPSLATE
                || material == Material.NETHERRACK
                || material == Material.END_STONE;
    }

    private record FakeOreData(Material originalMaterial, Material fakeMaterial, BukkitTask revertTask, UUID veinId) {
    }

    private record FakeVeinState(Location origin, int totalBlocks, int minedBlocks, int remainingBlocks) {
        private FakeVeinState withRemaining(int remainingBlocks) {
            return new FakeVeinState(origin, totalBlocks, minedBlocks, remainingBlocks);
        }

        private FakeVeinState withProgress(int minedBlocks, int remainingBlocks) {
            return new FakeVeinState(origin, totalBlocks, minedBlocks, remainingBlocks);
        }
    }
}
