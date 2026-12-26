package dev.hauntclient;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.Box;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;
import java.util.Deque;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.io.IOException;

public final class HauntModules {
    public enum Module {
        FULLBRIGHT("Pełna jasność", "Maksymalna jasność w grze", Category.RENDER),
        FPS_BOOST("Więcej FPS", "Wyłącza cienie bytów, aby odciążyć renderowanie", Category.RENDER),
        CUSTOM_CROSSHAIR("Celownik niestandardowy", "Wyświetla fioletowy celownik", Category.HUD),
        TRACERS("Namierzanie liniami", "Rysuje linie do pobliskich graczy", Category.RENDER),
        ITEM_ESP("Podświetlanie przedmiotów", "Podświetla upuszczone przedmioty; prawy przycisk zmienia kolor", Category.RENDER),
        BLOCK_ESP("Podświetlanie bloków", "Obrysowuje blok pod celownikiem i prowadzi do niego linię", Category.RENDER),
        NAMETAGS("Etykiety przedmiotów", "Pokazuje nazwy trzymanych przedmiotów nad graczami", Category.RENDER),
        AUTO_FISH("Automatyczne łowienie", "Automatycznie wyciąga rybę i zarzuca wędkę ponownie", Category.PLAYER),
        CPS_COUNTER("CPS Counter", "Show recent mouse clicks per second", Category.HUD),
        XRAY("Radar rud", "Radar rud na podstawie bloków przesłanych przez serwer", Category.RENDER),
        COORDINATES("Współrzędne", "Pokazuje współrzędne XYZ i wymiar", Category.HUD),
        FPS("Licznik FPS", "Pokazuje aktualną liczbę klatek na sekundę", Category.HUD),
        KEYSTROKES("Wciśnięte klawisze", "Pokazuje stan klawiszy ruchu", Category.HUD),
        ARMOR_HUD("Pasek pancerza", "Pokazuje założony pancerz", Category.PLAYER),
        TOGGLE_SPRINT("Przełącznik sprintu", "Biegnie podczas poruszania się do przodu", Category.MOVEMENT),
        AUTOWALK("Automatyczny marsz", "Automatycznie porusza postać do przodu", Category.MOVEMENT),
        JESUS("Chodzenie po wodzie", "Utrzymuje postać na powierzchni wody", Category.MOVEMENT),
        FLY("Latanie", "Latanie tylko wtedy, gdy serwer na nie zezwala", Category.MOVEMENT),
        BLOCK_INSPECTOR("Informacje o bloku", "Pokazuje blok znajdujący się pod celownikiem", Category.WORLD),
        AIM_ASSIST("Asystent celowania", "Płynnie śledzi pobliskie wrogie moby; nie namierza ani nie atakuje graczy", Category.COMBAT),
        KILL_AURA("Aura ataku", "Atakuje pobliskie wrogie moby i manekiny treningowe; nie atakuje graczy", Category.COMBAT),
        PLAYER_TRACKER("Śledzenie graczy", "Śledzi najbliższego widocznego gracza bez atakowania", Category.COMBAT),
        SECURITY_MONITOR("Monitor bezpieczeństwa", "Lokalnie wykrywa zmiany plików moda i konfiguracji; niczego nie wysyła", Category.WORLD),
        COPIER_VISUAL("Wizualna kopiarka", "Wyłącznie animacja po stronie klienta; nie tworzy przedmiotów ani nie wykonuje operacji ekwipunku", Category.WORLD),
        XCARRY("Zachowanie przedmiotów w craftingu", "Zachowuje przedmioty w polu craftingu po zamknięciu ekwipunku", Category.PLAYER),
        FREECAM("Swobodna kamera", "Pozwala poruszać kamerą bez poruszania postacią", Category.MOVEMENT),
        AUTO_TOOLS("Automatyczny dobór narzędzi", "Automatycznie wybiera najlepsze narzędzie z paska", Category.PLAYER),
        AUTO_EAT("Automatyczne jedzenie", "Automatycznie je z paska, gdy poziom głodu jest niski", Category.PLAYER),
        AUTO_TOTEM("Automatyczny totem", "Przenosi totem z ekwipunku do drugiej ręki", Category.PLAYER),
        FREELOOK("Swobodne rozglądanie", "Pozwala się rozglądać bez obracania postaci", Category.RENDER),
        BOAT_RECORDER("Nagrywanie trasy łodzią", "Nagrywa trasę łodzi; wyłączenie zapisuje ją lokalnie", Category.MOVEMENT),
        BOAT_REPLAY("Odtwarzanie trasy łodzią", "Automatycznie prowadzi łódź po zapisanej trasie i zatrzymuje ją na końcu", Category.MOVEMENT),
        AUTO_MARKET("Obserwator rynku", "Wykrywa nowe oferty w otwartym /ah i pokazuje ich ceny; zakup potwierdzasz ręcznie", Category.PLAYER);

        public final String title, description;
        public final Category category;
        Module(String title, String description, Category category) {
            this.title = title; this.description = description; this.category = category;
        }
    }
    public enum Category { COMBAT, MOVEMENT, RENDER, PLAYER, WORLD, HUD }
    public enum TracerTarget { PLAYERS, MOBS, BOTH }
    private static TracerTarget tracerTarget = TracerTarget.PLAYERS;
    public static TracerTarget getTracerTarget() { return tracerTarget; }
    public static void cycleTracerTarget() {
        tracerTarget = TracerTarget.values()[(tracerTarget.ordinal() + 1) % TracerTarget.values().length];
    }
    private static final Set<Module> ENABLED = EnumSet.noneOf(Module.class);
    private static final int[] ITEM_ESP_COLORS = {0xFFFF55FF, 0xFF55FFFF, 0xFFFFFF55, 0xFFFF5555, 0xFF55FF55, 0xFFFFFFFF};
    private static int itemEspColorIndex = 0;
    public static void cycleItemEspColor() { itemEspColorIndex = (itemEspColorIndex + 1) % ITEM_ESP_COLORS.length; }
    public static String getItemEspColorName() {
        return switch (itemEspColorIndex) {
            case 1 -> "CYAN"; case 2 -> "YELLOW"; case 3 -> "RED";
            case 4 -> "GREEN"; case 5 -> "WHITE"; default -> "MAGENTA";
        };
    }
    private static double previousGamma = 1.0;
    private static boolean gammaCaptured;
    private static boolean previousEntityShadows;
    private static boolean fpsSettingsCaptured;
    private static boolean previousLeftDown;
    private static boolean previousRightDown;
    private static final Deque<Long> CLICK_TIMES = new ArrayDeque<>();
    private static boolean previousAllowFlying;
    private static boolean previousFlying;
    private static int scanIndex;
    private static BlockPos scanOrigin;
    private static HostileEntity followTarget;
    private static PlayerEntity trackedPlayer;
    private static int securityScanTicks;
    private static boolean securityBaselineReady;
    private static String securityStatus = "waiting for local scan";
    private static String securitySignature = "";
    private static ArmorStandEntity freecamCamera;
    private static boolean autoEatUsing;
    private static int autoEatPreviousSlot = -1;
    private static int autoEatFoodSlot = -1;
    private static Vec3d freecamAnchor;
    private static long lastFollowRenderNanos;
    private static double previousBobberY = Double.NaN;
    private static long autoFishNextActionAt;
    private static final List<BoatWaypoint> BOAT_ROUTE = new ArrayList<>();
    private static int boatRecordTicks;
    private static int boatWaypointIndex;
    private static String boatStatus = "no saved route";
    private static boolean boatControlsActive;
    private static int marketScanTicks;
    private static String marketStatus = "otwórz /ah";
    private static final Set<String> MARKET_SEEN = new HashSet<>();
    private record BoatWaypoint(double x, double y, double z, float yaw) {}
    private static boolean autoFishHasCast;
    private static boolean autoFishRecastPending;
    private static final List<String> ORE_RESULTS = new ArrayList<>();
    private static final Set<String> XRAY_BLOCKS = new HashSet<>(List.of("coal_ore", "deepslate_coal_ore", "iron_ore", "deepslate_iron_ore", "gold_ore", "deepslate_gold_ore", "diamond_ore", "deepslate_diamond_ore", "emerald_ore", "deepslate_emerald_ore", "redstone_ore", "deepslate_redstone_ore", "lapis_ore", "deepslate_lapis_ore", "copper_ore", "deepslate_copper_ore", "ancient_debris"));
    private HauntModules() {}

    public static boolean isEnabled(Module module) { return ENABLED.contains(module); }
    public static boolean isXrayBlockSelected(String blockId) { return XRAY_BLOCKS.contains(blockId); }
    public static void toggleXrayBlock(String blockId) {
        if (!XRAY_BLOCKS.remove(blockId)) XRAY_BLOCKS.add(blockId);
        ORE_RESULTS.clear();
        scanIndex = 0;
        scanOrigin = null;
    }
    public static int getXrayBlockCount() { return XRAY_BLOCKS.size(); }

    public static void toggle(Module module) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (module == Module.FLY && client.player != null && !client.player.getAbilities().allowFlying) {
            client.player.sendMessage(net.minecraft.text.Text.literal("§cSerwer nie przyznał uprawnienia do latania."), true);
            return;
        }
        if (ENABLED.remove(module)) {
            if (module == Module.FULLBRIGHT && client.options != null && gammaCaptured) {
                client.options.getGamma().setValue(previousGamma);
                gammaCaptured = false;
            }
            if (module == Module.FLY && client.player != null) {
                var abilities = client.player.getAbilities();
                abilities.flying = previousFlying && abilities.allowFlying;
            }
            if (module == Module.XRAY) { ORE_RESULTS.clear(); scanIndex = 0; scanOrigin = null; }
            if (module == Module.AUTO_FISH) { autoFishHasCast = false; autoFishRecastPending = false; previousBobberY = Double.NaN; }
            if (module == Module.FREECAM) stopFreecam(client);
            if (module == Module.AUTO_EAT) stopAutoEat(client);
            if (module == Module.FREELOOK) Freelook.stop(client);
            if (module == Module.BOAT_RECORDER) finishBoatRecording(client);
            if (module == Module.BOAT_REPLAY) stopBoatReplay(client, "stopped");
            if (module == Module.AUTO_MARKET) { MARKET_SEEN.clear(); marketStatus = "wyłączony"; }
            if (module == Module.AUTOWALK && client.options != null) client.options.forwardKey.setPressed(false);
        } else {
            ENABLED.add(module);
            if (module == Module.FREELOOK) Freelook.start(client);
            if (module == Module.BOAT_RECORDER) startBoatRecording(client);
            if (module == Module.BOAT_REPLAY) startBoatReplay(client);
            if (module == Module.AUTO_MARKET) { MARKET_SEEN.clear(); marketScanTicks = 0; marketStatus = "czekam na /ah"; }
            if (module == Module.FULLBRIGHT && client.options != null) {
                previousGamma = client.options.getGamma().getValue();
                gammaCaptured = true;
                client.options.getGamma().setValue(1.0);
            }
            if (module == Module.FLY && client.player != null) {
                var abilities = client.player.getAbilities();
                previousAllowFlying = abilities.allowFlying;
                previousFlying = abilities.flying;
                // Never grant flight locally: the server must allow it first.
                abilities.flying = true;
            }
        }
    }

    public static void tick(MinecraftClient client) {
        if (isEnabled(Module.AUTOWALK) && client.player != null && client.world != null
            && client.currentScreen == null && !client.player.isSpectator()) {
            client.options.forwardKey.setPressed(true);
        } else if (isEnabled(Module.AUTOWALK) && client.options != null && client.currentScreen != null) {
            client.options.forwardKey.setPressed(false);
        }
        if (isEnabled(Module.BOAT_RECORDER)) tickBoatRecorder(client);
        if (isEnabled(Module.BOAT_REPLAY)) tickBoatReplay(client);
        if (isEnabled(Module.AUTO_MARKET)) tickMarketObserver(client);
        if (isEnabled(Module.JESUS)) tickJesus(client);
        if (isEnabled(Module.FREECAM)) tickFreecam(client);
        if (isEnabled(Module.FREELOOK)) Freelook.tick(client);
        if (isEnabled(Module.AUTO_TOOLS)) tickAutoTools(client);
        if (isEnabled(Module.AUTO_TOTEM)) tickAutoTotem(client);
        if (isEnabled(Module.AUTO_EAT)) tickAutoEat(client);
        else if (autoEatUsing) stopAutoEat(client);
        if (isEnabled(Module.FLY) && client.player != null && !client.player.getAbilities().allowFlying) {
            ENABLED.remove(Module.FLY);
            client.player.sendMessage(net.minecraft.text.Text.literal("§cSerwer odebrał uprawnienie do latania."), true);
        }
        if (isEnabled(Module.CPS_COUNTER) && client.getWindow() != null) {
            long window = client.getWindow().getHandle();
            boolean leftDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_1) == GLFW.GLFW_PRESS;
            boolean rightDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_2) == GLFW.GLFW_PRESS;
            long now = System.currentTimeMillis();
            if (leftDown && !previousLeftDown) CLICK_TIMES.addLast(now);
            if (rightDown && !previousRightDown) CLICK_TIMES.addLast(now);
            previousLeftDown = leftDown;
            previousRightDown = rightDown;
            while (!CLICK_TIMES.isEmpty() && now - CLICK_TIMES.peekFirst() > 1000L) CLICK_TIMES.removeFirst();
        }
        if (isEnabled(Module.AUTO_FISH)) tickAutoFish(client);
        if (isEnabled(Module.AIM_ASSIST)) updateFollowAssist(client);
        else followTarget = null;
        if (isEnabled(Module.KILL_AURA)) tickKillAura(client);
        if (isEnabled(Module.PLAYER_TRACKER)) updatePlayerTracker(client);
        else trackedPlayer = null;
        if (isEnabled(Module.SECURITY_MONITOR)) tickSecurityMonitor(client);
        if (isEnabled(Module.XRAY) && client.player != null && client.world != null) {
            scanNearbyOresIncrementally(client);
        }
    }


    /** Passive market observer: reads visible screen slots only; no clicks or refreshes. */
    private static void tickMarketObserver(MinecraftClient client) {
        if (client.player == null || client.currentScreen == null
            || client.player.currentScreenHandler == null
            || client.player.currentScreenHandler.syncId == 0) {
            marketStatus = "otwórz /ah";
            return;
        }
        if (++marketScanTicks < 10) return;
        marketScanTicks = 0;
        int found = 0;
        for (int i = 0; i < client.player.currentScreenHandler.slots.size(); i++) {
            ItemStack stack = client.player.currentScreenHandler.getSlot(i).getStack();
            if (stack.isEmpty()) continue;
            String itemName = stack.getName().getString();
            StringBuilder loreText = new StringBuilder();
            var lore = stack.get(DataComponentTypes.LORE);
            if (lore != null) {
                for (Text line : lore.lines()) loreText.append(line.getString()).append(' ');
            }
            String combined = itemName + " " + loreText;
            java.util.regex.Matcher priceMatcher = java.util.regex.Pattern
                .compile("\\(([0-9][0-9, .]*)\\)").matcher(combined);
            if (!priceMatcher.find()) continue;
            String digits = priceMatcher.group(1).replaceAll("[^0-9]", "");
            if (digits.isEmpty()) continue;
            String key = i + "|" + itemName + "|" + digits;
            found++;
            if (MARKET_SEEN.add(key)) {
                client.player.sendMessage(Text.literal("§d[Haunt Rynek] §f" + itemName
                    + " §7— §a$" + digits + " §8(slot " + i + ")"), false);
            }
        }
        marketStatus = "skan: " + found + " ofert • nowe zgłoszenia na czacie";
        if (MARKET_SEEN.size() > 500) MARKET_SEEN.clear();
    }

    /**
     * Local-only integrity overview. Reads filenames and file metadata in the Minecraft
     * mods/config directories; it never reads credentials, session tokens, chat, or file contents.
     * Nothing is transmitted over the network.
     */
    private static void tickSecurityMonitor(MinecraftClient client) {
        if (client == null || client.runDirectory == null) return;
        if (++securityScanTicks < 100) return; // Scan every ~5 seconds at 20 TPS.
        securityScanTicks = 0;
        Path root = client.runDirectory.toPath();
        try {
            String mods = directoryMetadata(root.resolve("mods"));
            String configs = directoryMetadata(root.resolve("config"));
            String signature = mods + "|" + configs;
            int modCount = countFiles(mods);
            int configCount = countFiles(configs);
            if (!securityBaselineReady) {
                securitySignature = signature;
                securityBaselineReady = true;
                securityStatus = "local scan OK | mods " + modCount + " | configs " + configCount;
            } else if (!securitySignature.equals(signature)) {
                securitySignature = signature;
                securityStatus = "file changes detected | mods " + modCount + " | configs " + configCount;
            } else {
                securityStatus = "no file changes | mods " + modCount + " | configs " + configCount;
            }
        } catch (IOException ex) {
            securityStatus = "could not scan mods/config folders";
        }
    }

    private static String directoryMetadata(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) return "missing";
        try (var stream = Files.list(directory)) {
            return stream.filter(Files::isRegularFile)
                .map(path -> {
                    try {
                        FileTime modified = Files.getLastModifiedTime(path);
                        return path.getFileName().toString() + ":" + Files.size(path) + ":" + modified.toMillis();
                    } catch (IOException ex) {
                        return path.getFileName().toString() + ":unreadable";
                    }
                })
                .sorted()
                .collect(java.util.stream.Collectors.joining(","));
        }
    }

    private static int countFiles(String metadata) {
        if (metadata.isEmpty() || metadata.equals("missing")) return 0;
        return metadata.split(",").length;
    }

    private static Path boatRoutePath(MinecraftClient client) {
        return client.runDirectory.toPath().resolve("hauntclient").resolve("boat-route.txt");
    }

    private static void startBoatRecording(MinecraftClient client) {
        BOAT_ROUTE.clear();
        boatRecordTicks = 0;
        if (client.player == null || !(client.player.getVehicle() instanceof BoatEntity)) {
            ENABLED.remove(Module.BOAT_RECORDER);
            boatStatus = "enter a boat first";
            if (client.player != null) client.player.sendMessage(Text.literal("§cWejdź do łódki, aby nagrać trasę."), true);
            return;
        }
        boatStatus = "recording route...";
        client.player.sendMessage(Text.literal("§dBoat Recorder: nagrywanie rozpoczęte."), true);
    }

    private static void tickBoatRecorder(MinecraftClient client) {
        if (client.player == null || !(client.player.getVehicle() instanceof BoatEntity boat)) {
            boatStatus = "recording paused - enter boat";
            return;
        }
        if (++boatRecordTicks % 5 != 0) return;
        Vec3d pos = boat.getPos();
        BoatWaypoint last = BOAT_ROUTE.isEmpty() ? null : BOAT_ROUTE.get(BOAT_ROUTE.size() - 1);
        if (last == null || Math.pow(pos.x-last.x,2)+Math.pow(pos.y-last.y,2)+Math.pow(pos.z-last.z,2) >= 0.45) {
            BOAT_ROUTE.add(new BoatWaypoint(pos.x, pos.y, pos.z, boat.getYaw()));
            boatStatus = "recording • " + BOAT_ROUTE.size() + " points";
        }
    }

    private static void finishBoatRecording(MinecraftClient client) {
        if (BOAT_ROUTE.size() < 2) {
            boatStatus = "route too short";
            return;
        }
        try {
            Path path = boatRoutePath(client);
            Files.createDirectories(path.getParent());
            List<String> lines = new ArrayList<>();
            for (BoatWaypoint point : BOAT_ROUTE)
                lines.add(point.x + "," + point.y + "," + point.z + "," + point.yaw);
            Files.write(path, lines);
            boatStatus = "saved • " + BOAT_ROUTE.size() + " points";
            if (client.player != null) client.player.sendMessage(Text.literal("§dBoat Recorder: zapisano trasę (" + BOAT_ROUTE.size() + " punktów)."), true);
        } catch (IOException ex) {
            boatStatus = "could not save route";
        }
    }

    private static void startBoatReplay(MinecraftClient client) {
        if (client.player == null || !(client.player.getVehicle() instanceof BoatEntity)) {
            ENABLED.remove(Module.BOAT_REPLAY);
            boatStatus = "enter a boat first";
            if (client.player != null) client.player.sendMessage(Text.literal("§cWsiądź do łódki przed startem trasy."), true);
            return;
        }
        try {
            Path path = boatRoutePath(client);
            if (!Files.isRegularFile(path)) throw new IOException("route missing");
            BOAT_ROUTE.clear();
            for (String line : Files.readAllLines(path)) {
                String[] p = line.split(",");
                if (p.length != 4) continue;
                BOAT_ROUTE.add(new BoatWaypoint(Double.parseDouble(p[0]), Double.parseDouble(p[1]),
                    Double.parseDouble(p[2]), Float.parseFloat(p[3])));
            }
            if (BOAT_ROUTE.size() < 2) throw new IOException("route too short");
            boatWaypointIndex = 1;
            boatStatus = "replaying • 0/" + BOAT_ROUTE.size();
        } catch (Exception ex) {
            ENABLED.remove(Module.BOAT_REPLAY);
            boatStatus = "no valid saved route";
            client.player.sendMessage(Text.literal("§cBrak poprawnej zapisanej trasy łódki."), true);
        }
    }

    private static void tickBoatReplay(MinecraftClient client) {
        if (client.player == null || client.options == null
            || !(client.player.getVehicle() instanceof BoatEntity boat)) {
            stopBoatReplay(client, "boat lost • stopped");
            return;
        }
        if (boatWaypointIndex >= BOAT_ROUTE.size()) {
            stopBoatReplay(client, "finish reached • stopped");
            client.player.sendMessage(Text.literal("§dBoat Replay: meta osiągnięta, łódka zatrzymana."), true);
            return;
        }
        BoatWaypoint target = BOAT_ROUTE.get(boatWaypointIndex);
        Vec3d pos = boat.getPos();
        double dx = target.x - pos.x, dz = target.z - pos.z;
        double distance = Math.sqrt(dx*dx + dz*dz);
        if (distance < 1.7) {
            boatWaypointIndex++;
            boatStatus = "replaying • " + Math.min(boatWaypointIndex, BOAT_ROUTE.size()) + "/" + BOAT_ROUTE.size();
            return;
        }
        float wantedYaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float difference = MathHelper.wrapDegrees(wantedYaw - client.player.getYaw());
        client.player.setYaw(client.player.getYaw() + MathHelper.clamp(difference, -5.0f, 5.0f));
        client.player.setPitch(0.0f);
        client.options.forwardKey.setPressed(Math.abs(difference) < 70.0f);
        client.options.leftKey.setPressed(difference < -7.0f);
        client.options.rightKey.setPressed(difference > 7.0f);
        boatControlsActive = true;
        boatStatus = "replaying • " + boatWaypointIndex + "/" + BOAT_ROUTE.size();
    }

    private static void stopBoatReplay(MinecraftClient client, String status) {
        if (client.options != null && boatControlsActive) {
            client.options.forwardKey.setPressed(false);
            client.options.leftKey.setPressed(false);
            client.options.rightKey.setPressed(false);
        }
        boatControlsActive = false;
        ENABLED.remove(Module.BOAT_REPLAY);
        boatStatus = status;
    }

    /** Keeps the player at the water surface; does not alter movement on dry land. */
    private static void tickJesus(MinecraftClient client) {
        if (client.player == null || client.world == null || client.currentScreen != null) return;
        var player = client.player;
        if (player.isTouchingWater() && !player.isSubmergedInWater()
            && !player.isSneaking()) {
            Vec3d velocity = player.getVelocity();
            player.setVelocity(velocity.x, Math.max(velocity.y, 0.08), velocity.z);
            player.fallDistance = 0.0f;
        }
    }

    /** Selects the fastest suitable tool from the hotbar while the player is mining a block. */
    private static void tickAutoTools(MinecraftClient client) {
        if (client.player == null || client.world == null || client.currentScreen != null
            || !client.options.attackKey.isPressed()
            || !(client.crosshairTarget instanceof BlockHitResult hit)) return;

        var state = client.world.getBlockState(hit.getBlockPos());
        if (state.isAir() || state.getHardness(client.world, hit.getBlockPos()) < 0.0f) return;

        int currentSlot = client.player.getInventory().selectedSlot;
        ItemStack current = client.player.getInventory().getStack(currentSlot);
        float currentSpeed = current.getMiningSpeedMultiplier(state);
        boolean currentSuitable = current.isSuitableFor(state);
        int bestSlot = currentSlot;
        float bestSpeed = currentSpeed;
        boolean bestSuitable = currentSuitable;

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = client.player.getInventory().getStack(slot);
            if (stack.isEmpty()) continue;
            float speed = stack.getMiningSpeedMultiplier(state);
            boolean suitable = stack.isSuitableFor(state);
            if ((suitable && !bestSuitable)
                || (suitable == bestSuitable && speed > bestSpeed + 0.01f)) {
                bestSlot = slot;
                bestSpeed = speed;
                bestSuitable = suitable;
            }
        }
        if (bestSlot != currentSlot) client.player.getInventory().selectedSlot = bestSlot;
    }

    /** Moves a totem from the main inventory or hotbar into the offhand using normal inventory clicks. */
    private static void tickAutoTotem(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null
            || client.currentScreen != null) return;

        var player = client.player;
        if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)
            || !player.currentScreenHandler.getCursorStack().isEmpty()) return;

        int inventorySlot = -1;
        for (int i = 0; i < 36; i++) {
            if (player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                inventorySlot = i;
                break;
            }
        }
        if (inventorySlot < 0) return;

        // PlayerScreenHandler maps hotbar inventory slots 0-8 to handler slots 36-44.
        int sourceHandlerSlot = inventorySlot < 9 ? inventorySlot + 36 : inventorySlot;
        int syncId = player.currentScreenHandler.syncId;

        // Vanilla's offhand swap action (key/button 40) moves the item in one
        // inventory action instead of three separate pickup clicks.
        client.interactionManager.clickSlot(syncId, sourceHandlerSlot, 40,
            SlotActionType.SWAP, player);
    }

    /** Eats the best available hotbar food when hunger drops to 16 or less. */
    private static void tickAutoEat(MinecraftClient client) {
        if (client.player == null || client.options == null || client.currentScreen != null) {
            if (autoEatUsing) stopAutoEat(client);
            return;
        }

        var player = client.player;
        if (autoEatUsing) {
            ItemStack activeFood = player.getInventory().getStack(autoEatFoodSlot);
            if (player.getHungerManager().getFoodLevel() >= 20
                || activeFood.isEmpty()
                || activeFood.get(DataComponentTypes.FOOD) == null
                || player.getInventory().selectedSlot != autoEatFoodSlot) {
                stopAutoEat(client);
                return;
            }
            client.options.useKey.setPressed(true);
            return;
        }

        if (player.getHungerManager().getFoodLevel() > 16 || player.isUsingItem()) return;

        int bestSlot = -1;
        int bestNutrition = -1;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            FoodComponent food = stack.get(DataComponentTypes.FOOD);
            if (food != null && food.nutrition() > bestNutrition) {
                bestNutrition = food.nutrition();
                bestSlot = slot;
            }
        }
        if (bestSlot < 0) return;

        autoEatPreviousSlot = player.getInventory().selectedSlot;
        autoEatFoodSlot = bestSlot;
        player.getInventory().selectedSlot = bestSlot;
        autoEatUsing = true;
        client.options.useKey.setPressed(true);
    }

    private static void stopAutoEat(MinecraftClient client) {
        if (client.options != null) client.options.useKey.setPressed(false);
        if (client.player != null && autoEatPreviousSlot >= 0
            && autoEatFoodSlot >= 0
            && client.player.getInventory().selectedSlot == autoEatFoodSlot) {
            client.player.getInventory().selectedSlot = autoEatPreviousSlot;
        }
        autoEatUsing = false;
        autoEatPreviousSlot = -1;
        autoEatFoodSlot = -1;
    }

    /** Starts a detached client-side camera; the real player is held at the starting position. */
    private static void tickFreecam(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            if (freecamCamera != null) stopFreecam(client);
            return;
        }
        PlayerEntity player = client.player;
        if (freecamCamera == null) {
            freecamAnchor = player.getPos();
            freecamCamera = EntityType.ARMOR_STAND.create(client.world, SpawnReason.TRIGGERED);
            if (freecamCamera == null) {
                ENABLED.remove(Module.FREECAM);
                return;
            }
            freecamCamera.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(),
                player.getYaw(), player.getPitch());
            freecamCamera.setInvisible(true);
            freecamCamera.setNoGravity(true);
            freecamCamera.setInvulnerable(true);
            // Detached camera should pass through blocks and entities like a typical client freecam.
            freecamCamera.noClip = true;
            client.world.addEntity(freecamCamera);
            client.setCameraEntity(freecamCamera);
        }

        // Keep the actual player stationary while the detached camera is moved locally.
        player.setPosition(freecamAnchor);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;

        float yaw = freecamCamera.getYaw();
        double forward = (client.options.forwardKey.isPressed() ? 1.0 : 0.0)
            - (client.options.backKey.isPressed() ? 1.0 : 0.0);
        double strafe = (client.options.leftKey.isPressed() ? 1.0 : 0.0)
            - (client.options.rightKey.isPressed() ? 1.0 : 0.0);
        double vertical = (client.options.jumpKey.isPressed() ? 1.0 : 0.0)
            - (client.options.sneakKey.isPressed() ? 1.0 : 0.0);
        double length = Math.sqrt(forward * forward + strafe * strafe);
        if (length > 0.0) {
            forward /= length;
            strafe /= length;
        }
        double speed = client.options.sprintKey.isPressed() ? 0.9 : 0.35;
        double radians = Math.toRadians(yaw);
        double dx = (-Math.sin(radians) * forward + Math.cos(radians) * strafe) * speed;
        double dz = ( Math.cos(radians) * forward + Math.sin(radians) * strafe) * speed;
        freecamCamera.setPosition(freecamCamera.getX() + dx,
            freecamCamera.getY() + vertical * speed,
            freecamCamera.getZ() + dz);
    }

    private static void stopFreecam(MinecraftClient client) {
        if (freecamCamera != null) {
            if (client.getCameraEntity() == freecamCamera && client.player != null)
                client.setCameraEntity(client.player);
            if (client.world != null)
                client.world.removeEntity(freecamCamera.getId(), net.minecraft.entity.Entity.RemovalReason.DISCARDED);
            freecamCamera = null;
        }
        if (client.player != null && freecamAnchor != null) {
            client.player.setPosition(freecamAnchor);
            client.player.setVelocity(Vec3d.ZERO);
            client.player.fallDistance = 0;
        }
        freecamAnchor = null;
    }

    /** Gentle PvE aim help: hostile mobs only; never targets players or attacks. */
    private static void tickAimAssist(MinecraftClient client) {
        if (client.player == null || client.world == null || client.currentScreen != null) return;
        HostileEntity target = null;
        double bestDistance = 6.0 * 6.0;
        for (HostileEntity mob : client.world.getEntitiesByClass(
            HostileEntity.class, client.player.getBoundingBox().expand(6.0),
            entity -> entity.isAlive() && !entity.isSpectator() && client.player.canSee(entity)
        )) {
            double distance = client.player.squaredDistanceTo(mob);
            if (distance < bestDistance) {
                bestDistance = distance;
                target = mob;
            }
        }
        if (target == null) return;
        Vec3d delta = target.getEyePos().subtract(client.player.getEyePos());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float wantedYaw = (float)(Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
        float wantedPitch = (float)-Math.toDegrees(Math.atan2(delta.y, horizontal));
        float yaw = client.player.getYaw()
            + MathHelper.wrapDegrees(wantedYaw - client.player.getYaw()) * 0.18f;
        float pitch = client.player.getPitch()
            + (wantedPitch - client.player.getPitch()) * 0.18f;
        client.player.setYaw(yaw);
        client.player.setPitch(MathHelper.clamp(pitch, -90.0f, 90.0f));
    }

    /** Selects the nearest visible player for a non-attacking HUD indicator. */
    private static void updatePlayerTracker(MinecraftClient client) {
        if (client.player == null || client.world == null || client.currentScreen != null) {
            trackedPlayer = null;
            return;
        }
        PlayerEntity nearest = null;
        double nearestDistance = 32.0 * 32.0;
        for (PlayerEntity candidate : client.world.getPlayers()) {
            if (candidate == client.player || candidate.isSpectator() || !candidate.isAlive()
                || !client.player.canSee(candidate)) continue;
            double distance = client.player.squaredDistanceTo(candidate);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = candidate;
            }
        }
        trackedPlayer = nearest;
    }

    /** PvE-only combat helper: hostile mobs and armor-stand training dummies. */
    private static void tickKillAura(MinecraftClient client) {
        if (client.player == null || client.world == null || client.interactionManager == null
            || client.currentScreen != null || client.player.isSpectator()) return;

        final double range = 4.5;
        LivingEntity target = null;
        double nearestDistance = range * range;

        for (HostileEntity mob : client.world.getEntitiesByClass(
            HostileEntity.class,
            client.player.getBoundingBox().expand(range),
            entity -> entity.isAlive() && !entity.isSpectator()
                && !entity.isInvulnerable() && client.player.canSee(entity)
        )) {
            double distance = client.player.squaredDistanceTo(mob);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                target = mob;
            }
        }

        for (ArmorStandEntity dummy : client.world.getEntitiesByClass(
            ArmorStandEntity.class,
            client.player.getBoundingBox().expand(range),
            entity -> entity.isAlive() && !entity.isInvulnerable()
        )) {
            double distance = client.player.squaredDistanceTo(dummy);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                target = dummy;
            }
        }

        if (target != null && client.player.getAttackCooldownProgress(0.5f) >= 1.0f) {
            client.interactionManager.attackEntity(client.player, target);
            client.player.swingHand(Hand.MAIN_HAND);
        }
    }

    /**
     * Finds a nearby open water surface, aims the rod toward it, casts when no
     * bobber exists, and reels when the bobber is pulled sharply underwater.
     */
    private static void tickAutoFish(MinecraftClient client) {
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        if (!client.player.getMainHandStack().isOf(Items.FISHING_ROD)) return;

        long now = System.currentTimeMillis();
        FishingBobberEntity bobber = client.player.fishHook;
        if (bobber != null) {
            autoFishHasCast = true;
            double bobberY = bobber.getY();
            double velocityY = bobber.getVelocity().y;
            boolean bobberSinking = bobber.isTouchingWater()
                && !Double.isNaN(previousBobberY)
                && bobberY < previousBobberY - 0.035
                && velocityY < -0.025;
            previousBobberY = bobberY;
            if (bobberSinking && now >= autoFishNextActionAt) {
                client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
                client.player.swingHand(Hand.MAIN_HAND);
                autoFishNextActionAt = now + 850L;
                autoFishRecastPending = true;
                previousBobberY = 0.0;
            }
            return;
        }

        previousBobberY = 0.0;
        if ((!autoFishHasCast || autoFishRecastPending) && now >= autoFishNextActionAt) {
            BlockPos waterTarget = findNearbyWater(client);
            if (waterTarget == null) return;
            aimAtWater(client, waterTarget);
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            client.player.swingHand(Hand.MAIN_HAND);
            autoFishHasCast = true;
            autoFishRecastPending = false;
            autoFishNextActionAt = now + 1100L;
        }
    }

    /** Chooses the nearest still-water block with air above it, within fishing range. */
    private static BlockPos findNearbyWater(MinecraftClient client) {
        BlockPos origin = client.player.getBlockPos();
        BlockPos best = null;
        double bestDistance = 18.0 * 18.0;
        for (int dx = -18; dx <= 18; dx++) {
            for (int dz = -18; dz <= 18; dz++) {
                for (int dy = -5; dy <= 5; dy++) {
                    BlockPos pos = origin.add(dx, dy, dz);
                    var fluid = client.world.getFluidState(pos);
                    if (!fluid.isStill() || !fluid.isOf(net.minecraft.fluid.Fluids.WATER)
                        || !client.world.getBlockState(pos.up()).isAir()) continue;
                    double distance = client.player.squaredDistanceTo(
                        pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = pos.toImmutable();
                    }
                }
            }
        }
        return best;
    }

    /** Rotates the view toward the selected water surface before casting. */
    private static void aimAtWater(MinecraftClient client, BlockPos water) {
        Vec3d eye = client.player.getEyePos();
        Vec3d target = new Vec3d(water.getX() + 0.5, water.getY() + 0.82, water.getZ() + 0.5);
        Vec3d delta = target.subtract(eye);
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        client.player.setYaw(yaw);
        client.player.setPitch(MathHelper.clamp(pitch, -90.0f, 90.0f));
    }
    private static void updateFollowAssist(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            followTarget = null;
            return;
        }

        HostileEntity nearest = null;
        double bestDistance = 32.0 * 32.0;
        for (HostileEntity candidate : client.world.getEntitiesByClass(
            HostileEntity.class, client.player.getBoundingBox().expand(32.0),
            entity -> entity.isAlive() && !entity.isSpectator() && client.player.canSee(entity))) {
            double distance = client.player.squaredDistanceTo(candidate);
            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = candidate;
            }
        }
        followTarget = nearest;
        // Camera smoothing is applied by the render-frame callback below.
    }

    /**
     * Interpolates the camera every rendered frame instead of applying a visible
     * step once per game tick. This keeps the on-screen tracking smooth at
     * different frame rates while leaving player movement and attacks untouched.
     */
    public static void renderFollowAssist() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!isEnabled(Module.AIM_ASSIST) || client.player == null
            || client.world == null || followTarget == null || !followTarget.isAlive()) return;

        var from = client.player.getEyePos();
        var to = followTarget.getEyePos();
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float wantedYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float wantedPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));

        // Exponential interpolation makes the smoothing independent of FPS.
        long now = System.nanoTime();
        float frameSeconds = lastFollowRenderNanos == 0L ? 1.0f / 60.0f
            : Math.min(0.05f, Math.max(0.0f, (now - lastFollowRenderNanos) / 1_000_000_000.0f));
        lastFollowRenderNanos = now;
        float frameFactor = 1.0f - (float) Math.exp(-18.0f * frameSeconds);
        float yaw = client.player.getYaw()
            + MathHelper.wrapDegrees(wantedYaw - client.player.getYaw()) * frameFactor;
        float pitch = client.player.getPitch()
            + (wantedPitch - client.player.getPitch()) * frameFactor;
        client.player.setYaw(yaw);
        client.player.setPitch(MathHelper.clamp(pitch, -90.0f, 90.0f));
    }

    private static void scanNearbyOresIncrementally(MinecraftClient client) {
        // Spread the same local scan over many ticks to avoid a one-tick CPU spike.
        final int widthX = 17;
        final int widthY = 11;
        final int widthZ = 17;
        final int total = widthX * widthY * widthZ;
        final int blocksPerTick = 160;

        if (scanOrigin == null || scanIndex == 0) {
            scanOrigin = client.player.getBlockPos();
            ORE_RESULTS.clear();
        }

        int checked = 0;
        while (checked < blocksPerTick && scanIndex < total && ORE_RESULTS.size() < 6) {
            int dx = scanIndex / (widthY * widthZ) - 8;
            int remainder = scanIndex % (widthY * widthZ);
            int dy = remainder / widthZ - 5;
            int dz = remainder % widthZ - 8;
            BlockPos pos = scanOrigin.add(dx, dy, dz);
            String id = net.minecraft.registry.Registries.BLOCK.getId(
                client.world.getBlockState(pos).getBlock()
            ).getPath();
            if (XRAY_BLOCKS.contains(id)) {
                ORE_RESULTS.add(id.replace('_', ' ') + " "
                    + pos.getX() + " " + pos.getY() + " " + pos.getZ());
            }
            scanIndex++;
            checked++;
        }

        if (scanIndex >= total || ORE_RESULTS.size() >= 6) {
            scanIndex = 0;
            scanOrigin = null;
        }
    }

    public static void registerHud() {
        HudRenderCallback.EVENT.register((context, tickCounter) -> renderHud(context));
        WorldRenderEvents.AFTER_ENTITIES.register(HauntModules::renderTracers);
    }

    /** World-space visual lines to nearby living entities; does not interact with targets. */
    private static void renderTracers(WorldRenderContext context) {
        if ((!isEnabled(Module.TRACERS) && !isEnabled(Module.BLOCK_ESP)
            && !isEnabled(Module.ITEM_ESP) && !isEnabled(Module.NAMETAGS))
            || context.world() == null || context.matrixStack() == null
            || context.consumers() == null) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        Vec3d camera = context.camera().getPos();
        // Vertices are transformed into camera-relative space below, so the line
        // must start at the camera origin rather than 0.35 blocks below it.
        Vec3d start = Vec3d.ZERO;
        var matrices = context.matrixStack();
        matrices.push();
        matrices.translate(-camera.x, -camera.y, -camera.z);
        var entry = matrices.peek();
        VertexConsumer lines = context.consumers().getBuffer(RenderLayer.getLines());

        if (isEnabled(Module.BLOCK_ESP)
            && client.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult blockHit) {
            BlockPos targetPos = blockHit.getBlockPos();
            if (!context.world().getBlockState(targetPos).isAir()) {
                Box blockBox = new Box(targetPos).offset(-camera.x, -camera.y, -camera.z);
                drawBoxLines(lines, entry, blockBox, 0xFF55FFFF);
                Vec3d blockCenter = Vec3d.ofCenter(targetPos);
                lines.vertex(entry.getPositionMatrix(), (float) start.x, (float) start.y, (float) start.z)
                    .color(85, 255, 255, 230).normal(entry, 0.0f, 1.0f, 0.0f);
                lines.vertex(entry.getPositionMatrix(), (float) blockCenter.x, (float) blockCenter.y, (float) blockCenter.z)
                    .color(85, 255, 255, 230).normal(entry, 0.0f, 1.0f, 0.0f);
            }
        }

        if (isEnabled(Module.NAMETAGS)) {
            TextRenderer textRenderer = client.textRenderer;
            for (PlayerEntity other : context.world().getPlayers()) {
                if (other == client.player || !other.isAlive()
                    || client.player.squaredDistanceTo(other) > 48.0 * 48.0) continue;
                ItemStack mainHand = other.getMainHandStack();
                ItemStack offHand = other.getOffHandStack();
                String heldItems = "";
                if (!mainHand.isEmpty()) heldItems = mainHand.getName().getString()
                    + (mainHand.getCount() > 1 ? " x" + mainHand.getCount() : "");
                if (!offHand.isEmpty()) {
                    String offLabel = offHand.getName().getString()
                        + (offHand.getCount() > 1 ? " x" + offHand.getCount() : "");
                    heldItems = heldItems.isEmpty() ? offLabel : heldItems + " | " + offLabel;
                }
                if (!heldItems.isEmpty()) {
                    drawWorldLabel(context, Text.literal(heldItems), other.getX(),
                        other.getY() + other.getHeight() + 0.35, other.getZ(),
                        0xFFFFD27A, textRenderer);
                }
            }
        }

        if (isEnabled(Module.ITEM_ESP)) {
            int color = ITEM_ESP_COLORS[itemEspColorIndex];
            for (ItemEntity item : context.world().getEntitiesByClass(
                ItemEntity.class,
                client.player.getBoundingBox().expand(48.0),
                e -> e.isAlive() && !e.getStack().isEmpty()
            )) {
                Box box = item.getBoundingBox().expand(0.06).offset(-camera.x, -camera.y, -camera.z);
                drawBoxLines(lines, entry, box, color);
            }
        }

        if (isEnabled(Module.TRACERS)) {
            if (tracerTarget == TracerTarget.PLAYERS || tracerTarget == TracerTarget.BOTH) {
                for (PlayerEntity other : context.world().getPlayers()) {
                    if (other == client.player || !other.isAlive() || other.isSpectator()
                        || client.player.squaredDistanceTo(other) > 48.0 * 48.0) continue;
                    Vec3d end = other.getPos().add(0.0, other.getHeight() * 0.5, 0.0);
                    lines.vertex(entry.getPositionMatrix(), (float) start.x, (float) start.y, (float) start.z)
                        .color(255, 116, 70, 210).normal(entry, 0.0f, 1.0f, 0.0f);
                    lines.vertex(entry.getPositionMatrix(), (float) end.x, (float) end.y, (float) end.z)
                        .color(255, 116, 70, 210).normal(entry, 0.0f, 1.0f, 0.0f);
                }
            }
            if (tracerTarget == TracerTarget.MOBS || tracerTarget == TracerTarget.BOTH) {
                for (LivingEntity mob : context.world().getEntitiesByClass(
                    LivingEntity.class,
                    client.player.getBoundingBox().expand(48.0),
                    e -> e.isAlive() && e != client.player && !(e instanceof PlayerEntity)
                        && !e.isSpectator()
                )) {
                    Vec3d end = mob.getPos().add(0.0, mob.getHeight() * 0.5, 0.0);
                    lines.vertex(entry.getPositionMatrix(), (float) start.x, (float) start.y, (float) start.z)
                        .color(166, 105, 220, 210).normal(entry, 0.0f, 1.0f, 0.0f);
                    lines.vertex(entry.getPositionMatrix(), (float) end.x, (float) end.y, (float) end.z)
                        .color(166, 105, 220, 210).normal(entry, 0.0f, 1.0f, 0.0f);
                }
            }
        }
        matrices.pop();
    }

    private static void drawWorldLabel(WorldRenderContext context, Text text,
            double x, double y, double z, int color, TextRenderer renderer) {
        Vec3d camera = context.camera().getPos();
        var matrices = context.matrixStack();
        matrices.push();
        matrices.translate(x - camera.x, y - camera.y, z - camera.z);
        matrices.multiply(context.camera().getRotation());
        matrices.scale(-0.025f, -0.025f, 0.025f);
        float centeredX = -renderer.getWidth(text) / 2.0f;
        renderer.draw(text, centeredX, 0.0f, color, true,
            matrices.peek().getPositionMatrix(), context.consumers(),
            TextRenderer.TextLayerType.NORMAL, 0x80000000,
            LightmapTextureManager.MAX_LIGHT_COORDINATE);
        matrices.pop();
    }

    private static void drawBoxLines(VertexConsumer lines, net.minecraft.client.util.math.MatrixStack.Entry entry, Box b, int color) {
        float r = ((color >> 16) & 255) / 255.0f;
        float g = ((color >> 8) & 255) / 255.0f;
        float bl = (color & 255) / 255.0f;
        float[][] p = {
            {(float)b.minX,(float)b.minY,(float)b.minZ}, {(float)b.maxX,(float)b.minY,(float)b.minZ},
            {(float)b.maxX,(float)b.minY,(float)b.maxZ}, {(float)b.minX,(float)b.minY,(float)b.maxZ},
            {(float)b.minX,(float)b.maxY,(float)b.minZ}, {(float)b.maxX,(float)b.maxY,(float)b.minZ},
            {(float)b.maxX,(float)b.maxY,(float)b.maxZ}, {(float)b.minX,(float)b.maxY,(float)b.maxZ}
        };
        int[][] edges = {{0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7}};
        for (int[] edge : edges) {
            float[] a = p[edge[0]], z = p[edge[1]];
            lines.vertex(entry.getPositionMatrix(), a[0], a[1], a[2]).color(r,g,bl,1.0f).normal(entry,0,1,0);
            lines.vertex(entry.getPositionMatrix(), z[0], z[1], z[2]).color(r,g,bl,1.0f).normal(entry,0,1,0);
        }
    }

    private static void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        renderFollowAssist();
        if (client.player == null || client.world == null || client.options.hudHidden) return;
        if (isEnabled(Module.COPIER_VISUAL)) renderCopierVisual(context, client);
        int x = 8, y = 8;
        if (isEnabled(Module.AUTO_MARKET)) { drawLine(context, "RYNEK: " + marketStatus, x, y); y += 12; }
        if (isEnabled(Module.BOAT_RECORDER) || isEnabled(Module.BOAT_REPLAY)) {
            drawLine(context, "BOAT: " + boatStatus, x, y); y += 12;
        }
        if (isEnabled(Module.FPS)) {
            drawLine(context, "FPS: " + client.getCurrentFps(), x, y); y += 12;
        }
        if (isEnabled(Module.COORDINATES)) {
            var pos = client.player.getBlockPos();
            String dim = client.world.getRegistryKey().getValue().getPath();
            drawLine(context, "XYZ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " [" + dim + "]", x, y);
            y += 12;
        }
        if (isEnabled(Module.KEYSTROKES)) {
            String keys = (client.options.forwardKey.isPressed() ? "[W]" : " W ")
                + (client.options.leftKey.isPressed() ? "[A]" : " A ")
                + (client.options.backKey.isPressed() ? "[S]" : " S ")
                + (client.options.rightKey.isPressed() ? "[D]" : " D ")
                + (client.options.jumpKey.isPressed() ? " [SPACE]" : "  SPACE ");
            drawLine(context, keys, x, y); y += 12;
        }
        if (isEnabled(Module.XRAY)) {
            drawLine(context, "X-RAY RADAR • SERVER-SENT BLOCKS ONLY", x, y); y += 12;
            for (String ore : ORE_RESULTS) { drawLine(context, ore, x, y); y += 12; }
        }
        if (isEnabled(Module.BLOCK_INSPECTOR) && client.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult hit) {
            var state = client.world.getBlockState(hit.getBlockPos());
            String id = net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).toString();
            drawLine(context, "BLOCK: " + id, x, y); y += 12;
        }
                if (isEnabled(Module.AIM_ASSIST)) {
            if (followTarget != null) {
                drawLine(context, "AIM ASSIST: " + followTarget.getName().getString() + "  " + String.format(java.util.Locale.ROOT, "%.1fm", client.player.distanceTo(followTarget)), x, y);
            } else {
                drawLine(context, "AIM ASSIST: waiting for a hostile mob", x, y);
            }
            y += 12;
        }
        if (isEnabled(Module.PLAYER_TRACKER)) {
            if (trackedPlayer != null) {
                drawLine(context, "PLAYER TRACKER: " + trackedPlayer.getName().getString() + "  "
                    + String.format(java.util.Locale.ROOT, "%.1fm", client.player.distanceTo(trackedPlayer)), x, y);
            } else {
                drawLine(context, "PLAYER TRACKER: no visible players nearby", x, y);
            }
            y += 12;
        }
        if (isEnabled(Module.CPS_COUNTER)) {
            drawLine(context, "CPS: " + CLICK_TIMES.size(), x, y); y += 12;
        }
        if (isEnabled(Module.SECURITY_MONITOR)) {
            drawLine(context, "SECURITY MONITOR: " + securityStatus, x, y); y += 12;
        }
        if (isEnabled(Module.CUSTOM_CROSSHAIR)) {
            int cx = context.getScaledWindowWidth() / 2;
            int cy = context.getScaledWindowHeight() / 2;
            int color = 0xFFE7D4FF;
            context.fill(cx - 7, cy, cx - 3, cy + 1, color);
            context.fill(cx + 4, cy, cx + 8, cy + 1, color);
            context.fill(cx, cy - 7, cx + 1, cy - 3, color);
            context.fill(cx, cy + 4, cx + 1, cy + 8, color);
            context.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFB77A58);
        }
        if (isEnabled(Module.ARMOR_HUD)) {
            int ax = 8, ay = context.getScaledWindowHeight() - 22;
            for (int i = 3; i >= 0; i--) {
                ItemStack stack = client.player.getInventory().getArmorStack(i);
                if (!stack.isEmpty()) { context.drawItem(stack, ax, ay); ax += 20; }
            }
        }
    }

    /** Large animated client-side copier overlay. Decorative only: no inventory or network actions. */
    private static void renderCopierVisual(DrawContext context, MinecraftClient client) {
        long now = System.currentTimeMillis();
        float phase = (now % 2400L) / 2400.0f;
        int sw = context.getScaledWindowWidth();
        int sh = context.getScaledWindowHeight();
        int w = Math.min(430, sw - 28);
        int h = 218;
        int x = (sw - w) / 2;
        int y = (sh - h) / 2;
        int purple = 0xFFB65CFF;
        int pale = 0xFFE9C9FF;

        // Dim the world behind the translucent modal and draw a layered purple frame.
        context.fill(0, 0, sw, sh, 0x5505000D);
        context.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0xAA8C32D8);
        context.fill(x, y, x + w, y + h, 0xF00B0716);
        context.fill(x + 1, y + 1, x + w - 1, y + 42, 0xFF1B102A);
        context.fill(x + 1, y + 41, x + w - 1, y + 43, purple);

        context.drawText(client.textRenderer, "✦  KOPIARKA", x + 18, y + 14, pale, true);
        context.drawText(client.textRenderer, "WIZUALNA SYMULACJA KOPIOWANIA", x + 18, y + 29, 0xFFBDA9D5, false);
        context.drawText(client.textRenderer, "×", x + w - 22, y + 13, pale, true);

        ItemStack held = client.player.getMainHandStack();
        int iconY = y + 68;
        int boxW = 82;
        int leftBox = x + 52;
        int rightBox = x + w - 52 - boxW;
        context.fill(leftBox, iconY, leftBox + boxW, iconY + 82, 0xFF211431);
        context.fill(leftBox, iconY, leftBox + boxW, iconY + 2, purple);
        context.fill(rightBox, iconY, rightBox + boxW, iconY + 82, 0xFF211431);
        context.fill(rightBox, iconY, rightBox + boxW, iconY + 2, purple);
        if (!held.isEmpty()) {
            context.drawItem(held, leftBox + 32, iconY + 29);
            context.drawItem(held, rightBox + 32, iconY + 29);
        } else {
            context.drawText(client.textRenderer, "?", leftBox + 37, iconY + 35, pale, true);
            context.drawText(client.textRenderer, "?", rightBox + 37, iconY + 35, pale, true);
        }
        int arrowX = x + w / 2 - 9;
        context.drawText(client.textRenderer, "»", arrowX, iconY + 31, purple, true);

        int barX = x + 34;
        int barY = y + 169;
        int barW = w - 68;
        context.fill(barX, barY, barX + barW, barY + 9, 0xFF30213F);
        int fillW = Math.max(12, Math.round((barW - 4) * phase));
        context.fill(barX + 2, barY + 2, barX + 2 + fillW, barY + 7, purple);
        context.drawCenteredTextWithShadow(client.textRenderer,
            "Kopiowanie wizualne...  •  TYLKO EFEKT", x + w / 2, y + 190, pale);
    }

    private static void drawLine(DrawContext context, String text, int x, int y) {
        int width = MinecraftClient.getInstance().textRenderer.getWidth(text);
        context.fill(x - 3, y - 2, x + width + 4, y + 11, 0x990D0715);
        context.drawText(MinecraftClient.getInstance().textRenderer, text, x, y, 0xFFE7D4FF, true);
    }
}
