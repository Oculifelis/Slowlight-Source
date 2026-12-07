package dev.slowlight.autotest;

import dev.slowlight.compat.AgeingRecipeCategory;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.lwjgl.sdl.SDLVideo;

/**
 * Client half of the play-test: makes a fresh superflat world, waits for {@link ServerChecks} to set the scene,
 * photographs the sealed kiln with the Jade overlay, the row by day and the JEI Patient Kiln page, then asks for
 * the seven-day sprint and photographs the lantern at night. Stops the client at the end.
 */
@EventBusSubscriber(modid = "slowlight_autotest", value = Dist.CLIENT)
public final class ClientDriver {
    private static final String WORLD = "sltest";
    private static final long TIMEOUT_NANOS = 8L * 60L * 1_000_000_000L;

    private static boolean creating;
    private static long startedAt;
    private static int idle;
    private static int step;
    private static int wait;
    private static boolean finished;

    private ClientDriver() {
    }

    @SubscribeEvent
    static void sound(PlaySoundEvent event) {
        if (ServerChecks.ON && event.getSound() != null && event.getSound().getIdentifier().getNamespace().equals("slowlight")) {
            ServerChecks.info("client.sound", "client asked to play " + event.getSound().getIdentifier() + " (" + event.getSound().getSource() + ")");
        }
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (!ServerChecks.ON || finished) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (startedAt != 0 && System.nanoTime() - startedAt > TIMEOUT_NANOS) {
            ServerChecks.fail("timeout", "client driver ran out of time at step " + step + ", server phase " + ServerChecks.phase);
            stop(mc);
            return;
        }
        try {
            drive(mc);
        } catch (Throwable t) {
            ServerChecks.LOG.error("SLTEST FAIL exception :: client step threw", t);
            stop(mc);
        }
    }

    private static void drive(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            if (!creating && mc.gui.screen() != null && !(mc.gui.screen() instanceof TitleScreen) && mc.gui.overlay() == null && ++idle > 200) {
                mc.gui.setScreen(new TitleScreen());
                idle = 0;
            }
            if (!creating && mc.gui.screen() instanceof TitleScreen title && mc.gui.overlay() == null) {
                creating = true;
                startedAt = System.nanoTime();
                ServerChecks.info("client", "title screen reached, window visible="
                        + ((SDLVideo.SDL_GetWindowFlags(mc.getWindow().handle()) & SDLVideo.SDL_WINDOW_HIDDEN) == 0 ? 1 : 0)
                        + ", focused=" + ((SDLVideo.SDL_GetWindowFlags(mc.getWindow().handle()) & SDLVideo.SDL_WINDOW_INPUT_FOCUS) != 0 ? 1 : 0));
                mc.options.pauseOnLostFocus = false;
                mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
                mc.options.renderDistance().set(5);
                mc.options.simulationDistance().set(5);
                LevelStorageSource source = mc.getLevelSource();
                if (source.levelExists(WORLD)) {
                    try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                        access.deleteLevel();
                    } catch (Exception e) {
                        ServerChecks.LOG.warn("SLTEST could not delete old world", e);
                    }
                }
                LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE,
                        new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261102L, false, false),
                        ra -> ra.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                                .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), title);
            }
            return;
        }
        if (mc.gui.screen() instanceof PauseScreen) {
            mc.gui.setScreen(null);
        }
        if (wait > 0) {
            wait--;
            return;
        }
        switch (step) {
            case 0 -> {
                if (ServerChecks.phase == ServerChecks.SCENE_READY) {
                    if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                    soundCheck(mc);
                    trimCheck(mc);
                    aerialCheck(mc);
                    step = 1;
                    wait = 80;
                }
            }
            case 1 -> {
                shot(mc, "1_kiln_sealed_jade");
                ServerChecks.clientWantsWideView = true;
                step = 2;
                wait = 60;
            }
            case 2 -> {
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                step = 21;
                wait = 5;
            }
            case 21 -> {
                shot(mc, "2_row_by_day");
                step = 3;
                wait = 5;
            }
            case 3 -> {
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                if (AutotestJeiPlugin.runtime == null) {
                    ServerChecks.fail("jei.runtime", "JEI runtime never became available");
                    step = 5;
                } else {
                    AutotestJeiPlugin.checkInfoPages();
                    TipChecks.run(mc);
                    AutotestJeiPlugin.runtime.getRecipesGui().showTypes(List.of(AgeingRecipeCategory.TYPE));
                    step = 4;
                    wait = 60;
                }
            }
            case 4 -> {
                ServerChecks.info("jei.screen", "screen open: " + (mc.gui.screen() == null ? null : mc.gui.screen().getClass().getName()));
                shot(mc, "3_jei_patient_kiln");
                step = 41;
                wait = 5;
            }
            case 41 -> {
                mc.gui.setScreen(null);
                step = 5;
                wait = 20;
            }
            case 5 -> {
                ServerChecks.clientWantsSprint = true;
                step = 6;
            }
            case 6 -> {
                if (ServerChecks.phase == ServerChecks.NIGHT_READY) {
                    if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                    step = 7;
                    wait = 80;
                }
            }
            case 7 -> {
                shot(mc, "4_lantern_at_night");
                ServerChecks.clientWantsKilnView = true;
                step = 71;
                wait = 5;
            }
            case 71 -> {
                if (ServerChecks.phase == ServerChecks.KILNS_READY) {
                    step = 72;
                    wait = 80;
                }
            }
            case 72 -> {
                shot(mc, "5_finished_in_kilns");
                ServerChecks.clientTookKilnShot = true;
                step = 73;
                wait = 5;
            }
            case 73 -> {
                if (ServerChecks.phase == ServerChecks.KILNS_CHECKED) {
                    ServerChecks.clientWantsLongView = true;
                    step = 74;
                }
            }
            case 74 -> {
                if (ServerChecks.phase == ServerChecks.LONG_READY) {
                    step = 75;
                    wait = 80;
                }
            }
            case 75 -> {
                shot(mc, "6_long_kilns_done");
                ServerChecks.clientTookLongShot = true;
                step = 76;
                wait = 5;
            }
            case 76 -> {
                if (ServerChecks.phase == ServerChecks.LONG_CHECKED) {
                    step = 77;
                    wait = 20;
                }
            }
            case 77 -> {
                // The guide book, opened the way Patchouli's API does it, if Patchouli is there.
                try {
                    Class<?> api = Class.forName("vazkii.patchouli.api.PatchouliAPI");
                    Object inst = api.getMethod("get").invoke(null);
                    inst.getClass().getMethod("openBookGUI", Identifier.class)
                            .invoke(inst, Identifier.fromNamespaceAndPath("slowlight", "guide"));
                    step = 78;
                    wait = 40;
                } catch (ReflectiveOperationException | LinkageError e) {
                    ServerChecks.info("guide", "Patchouli not available: " + e);
                    step = 8;
                }
            }
            case 78 -> {
                ServerChecks.check("client.guide_book_opens", mc.gui.screen() != null && mc.gui.screen().getClass().getName().contains("patchouli"),
                        "screen after opening the guide: " + (mc.gui.screen() == null ? null : mc.gui.screen().getClass().getName()));
                shot(mc, "7_guide_book");
                step = 79;
                wait = 5;
            }
            case 79 -> {
                mc.gui.setScreen(null);
                step = 8;
                wait = 10;
            }
            case 8 -> {
                mc.gui.setScreen(new Showcase());
                step = 81;
                wait = 30;
            }
            case 81 -> {
                shot(mc, "8_crafts_items");
                mc.gui.setScreen(null);
                CraftsChecks.clientWantsView = true;
                step = 82;
                wait = 5;
            }
            case 82 -> {
                if (CraftsChecks.viewReady) {
                    step = 83;
                    wait = 80;
                }
            }
            case 83 -> {
                shot(mc, "9_crafts_world");
                CraftsChecks.clientWantsGround = true;
                step = 84;
                wait = 5;
            }
            case 84 -> {
                if (CraftsChecks.groundReady) {
                    step = 85;
                    wait = 60;
                }
            }
            case 85 -> {
                shot(mc, "10_pressed_ground");
                for (var f : List.of(net.minecraft.world.item.Items.POPPY, net.minecraft.world.item.Items.CORNFLOWER,
                        net.minecraft.world.item.Items.OXEYE_DAISY, net.minecraft.world.item.Items.DANDELION,
                        net.minecraft.world.item.Items.ALLIUM, net.minecraft.world.item.Items.BLUE_ORCHID,
                        net.minecraft.world.item.Items.LILY_OF_THE_VALLEY, net.minecraft.world.item.Items.TORCHFLOWER,
                        net.minecraft.world.item.Items.RED_TULIP, net.minecraft.world.item.Items.AZURE_BLUET,
                        net.minecraft.world.item.Items.GLOW_LICHEN)) {
                    var l = dev.slowlight.client.FlowerColours.of(f);
                    ServerChecks.info("pressed.look", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(f) + " petals #"
                            + Integer.toHexString(l.petals()) + " centre #" + Integer.toHexString(l.centre()) + " bloom " + l.bloom()
                            + (l.twoTone() ? " two-tone" : "") + " glow " + l.glow() + " look "
                            + dev.slowlight.client.PressedLooks.of(f, l));
                }
                CraftsChecks.clientWantsStages = true;
                step = 200;
                wait = 5;
            }
            case 200 -> {
                if (CraftsChecks.stagesReady) {
                    step = 201;
                    wait = 80;
                }
            }
            case 201 -> {
                shot(mc, "10b_gloam_stages");
                GlassChecks.clientWantsWall = true;
                step = 86;
                wait = 5;
            }
            case 86 -> {
                if (GlassChecks.wallReady) {
                    step = 87;
                    wait = 80;
                }
            }
            case 87 -> {
                shot(mc, "11_glass_layouts");
                GlassChecks.clientWantsSandglass = true;
                step = 88;
                wait = 5;
            }
            case 88 -> {
                if (GlassChecks.sandglassReady) {
                    step = 89;
                    wait = 60;
                }
            }
            case 89 -> {
                shot(mc, "12_turn_00");
                GlassChecks.clientWantsTurn = true;
                turnFrame = 1;
                step = 90;
            }
            case 90 -> {
                // one picture a tick through the turn and a little after, for the flip gif
                shot(mc, String.format("12_turn_%02d", turnFrame));
                if (++turnFrame > dev.slowlight.block.SandglassBlock.TURN_TICKS + 8) {
                    JadeScenes.want = 1;
                    step = 92;
                }
            }
            case 92 -> {
                if (JadeScenes.ready == 1) {
                    if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                    step = 93;
                    wait = 60;
                }
            }
            case 93 -> {
                shot(mc, "13_press_jade");
                JadeScenes.want = 2;
                step = 94;
            }
            case 94 -> {
                if (JadeScenes.ready == 2) {
                    step = 95;
                    wait = 60;
                }
            }
            case 95 -> {
                shot(mc, "14_waystone_jade");
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                JadeScenes.want = 3;
                step = 96;
            }
            case 96 -> {
                if (JadeScenes.ready == 3) {
                    step = 97;
                    wait = 60;
                }
            }
            case 97 -> {
                shot(mc, "15_lanterns");
                step = 9;
                wait = 5;
            }
            default -> {
                exportIcons(mc);
                ServerChecks.info("client", "done");
                ServerChecks.phase = ServerChecks.DONE;
                stop(mc);
            }
        }
    }

    /** The new items drawn big on a plain screen: pressed flowers (each its own flower on a card), the press, the
     * candle, and every step of weathered Gloamwood. */
    private static final class Showcase extends net.minecraft.client.gui.screens.Screen {
        Showcase() {
            super(net.minecraft.network.chat.Component.literal("crafts"));
        }

        @Override
        public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float pt) {
        }

        @Override
        public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float pt) {
            g.fill(0, 0, width, height, 0xFF30343C);
            List<net.minecraft.world.item.ItemStack> stacks = new java.util.ArrayList<>();
            for (var f : List.of(net.minecraft.world.item.Items.POPPY, net.minecraft.world.item.Items.CORNFLOWER,
                    net.minecraft.world.item.Items.OXEYE_DAISY, net.minecraft.world.item.Items.TORCHFLOWER,
                    net.minecraft.world.item.Items.CHERRY_LEAVES, net.minecraft.world.item.Items.PEONY)) {
                stacks.add(dev.slowlight.SlowlightCrafts.pressed(f.builtInRegistryHolder()));
            }
            stacks.add(dev.slowlight.SlowlightCrafts.FLOWER_PRESS_ITEM.get().getDefaultInstance());
            stacks.add(dev.slowlight.SlowlightCrafts.SLOW_CANDLE_ITEM.get().getDefaultInstance());
            for (String id : List.of("gloamwood_planks", "faded_gloamwood_planks", "weathered_gloamwood_planks",
                    "silvered_gloamwood_planks", "waxed_silvered_gloamwood_planks", "silvered_gloamwood_stairs")) {
                stacks.add(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getValue(Identifier.fromNamespaceAndPath("slowlight", id))));
            }
            float scale = 3.5F;
            int cols = 6;
            for (int i = 0; i < stacks.size(); i++) {
                g.pose().pushMatrix();
                g.pose().translate(20 + (i % cols) * 18 * scale, 20 + (i / cols) * 18 * scale);
                g.pose().scale(scale, scale);
                g.item(stacks.get(i), 0, 0);
                g.pose().popMatrix();
            }
        }
    }

    private static void soundCheck(Minecraft mc) {
        for (String s : List.of("block.patient_kiln.seal", "block.patient_kiln.open")) {
            Identifier ev = Identifier.fromNamespaceAndPath("slowlight", s);
            ServerChecks.check("client.sounds_json." + s, mc.getSoundManager().getSoundEvent(ev) != null, ev + " known to the sound manager");
        }
        for (String s : List.of("patient_light", "a_week_in", "lantern_hours")) {
            Identifier ev = Identifier.fromNamespaceAndPath("slowlight", "music_disc." + s);
            Identifier ogg = Identifier.fromNamespaceAndPath("slowlight", "sounds/records/" + s + ".ogg");
            boolean known = mc.getSoundManager().getSoundEvent(ev) != null;
            boolean file = mc.getResourceManager().getResource(ogg).isPresent();
            ServerChecks.check("client.sounds_json." + s, known && file, ev + " known to the sound manager=" + known + ", " + ogg + " present=" + file);
        }
    }

    /** The trim's sprites made it into both atlases, and a trimmed chestplate's icon draws the shard-coloured trim. */
    private static void trimCheck(Minecraft mc) {
        // Item sprites have their own atlas now (they were in the block atlas).
        var blocks = mc.getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.ITEMS);
        Identifier missing = net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation();
        // 26.3: no armour trim atlas any more. Worn trims are the pattern texture recoloured at render time by the
        // material's palette (textures/palettes/<palette_id>), so check those textures are there.
        for (String s : List.of("slowlight:textures/trims/entity/humanoid/patience.png", "slowlight:textures/trims/entity/humanoid_leggings/patience.png",
                "slowlight:textures/palettes/trim/slowlight.png", "slowlight:textures/palettes/trim/still.png")) {
            Identifier id = Identifier.parse(s);
            ServerChecks.check("client.trim_texture." + id.getPath().substring(9).replace('/', '_').replace(".png", ""),
                    mc.getResourceManager().getResource(id).isPresent(), s + " present");
        }
        Identifier icon = Identifier.parse("minecraft:trims/items/chestplate_trim_slowlight");
        ServerChecks.check("client.trim_icon_sprite", !blocks.getSprite(icon).contents().name().equals(missing), icon + " in the items atlas");
        if (ServerChecks.trimmed != null) {
            net.minecraft.world.item.ItemStack chest = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE);
            chest.set(net.minecraft.core.component.DataComponents.TRIM, ServerChecks.trimmed);
            var state = new net.minecraft.client.renderer.item.ItemStackRenderState();
            mc.getItemModelResolver().updateForTopItem(state, chest, net.minecraft.world.item.ItemDisplayContext.GUI, mc.level, null, 0);
            boolean drawsTrim = quadSprites(state).contains(icon);
            ServerChecks.check("client.trimmed_chestplate_icon", drawsTrim, "iron chestplate with the shard trim draws " + icon);
        }
    }

    /** The sprites an item render state will draw. Its layers keep their quads private, so this reads them reflectively. */
    private static java.util.Set<Identifier> quadSprites(net.minecraft.client.renderer.item.ItemStackRenderState state) {
        java.util.Set<Identifier> out = new java.util.HashSet<>();
        for (var sprite : quadSpriteList(state)) {
            out.add(sprite.contents().name());
        }
        return out;
    }

    /** Every slowlight item's icon saved to run/icons/&lt;id&gt;.png for the review pages. 26.x has no immediate-mode
     *  item drawing to an off-screen target, so each icon is the first sprite its GUI model draws, at its own size
     *  (for a flat item that is the icon; for a block, its front face). */
    private static void exportIcons(Minecraft mc) {
        java.nio.file.Path dir = mc.gameDirectory.toPath().resolve("icons");
        int n = 0;
        try {
            java.nio.file.Files.createDirectories(dir);
            for (var e : net.minecraft.core.registries.BuiltInRegistries.ITEM.entrySet()) {
                Identifier id = e.getKey().identifier();
                if (!id.getNamespace().equals("slowlight")) continue;
                var state = new net.minecraft.client.renderer.item.ItemStackRenderState();
                mc.getItemModelResolver().updateForTopItem(state, new net.minecraft.world.item.ItemStack(e.getValue()),
                        net.minecraft.world.item.ItemDisplayContext.GUI, mc.level, null, 0);
                var sprites = quadSpriteList(state);
                if (sprites.isEmpty()) continue;
                sprites.get(0).contents().getOriginalImage().writeToFile(dir.resolve(id.getPath() + ".png"));
                n++;
            }
        } catch (java.io.IOException e) {
            ServerChecks.check("client.icon_export", false, e.toString());
        }
        // Block models may only draw block-atlas sprites on 26.x; the pearl is mapped into that atlas by
        // assets/minecraft/atlases/blocks.json. Without it the lantern's model is rejected and nothing is drawn.
        var lantern = new net.minecraft.client.renderer.item.ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(lantern, new net.minecraft.world.item.ItemStack(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse("slowlight:pearl_lantern"))),
                net.minecraft.world.item.ItemDisplayContext.GUI, mc.level, null, 0);
        var drawn = quadSprites(lantern);
        ServerChecks.check("client.pearl_lantern_model", drawn.contains(Identifier.parse("slowlight:block/pearl_lantern_pearl")),
                "pearl lantern draws " + drawn);
        ServerChecks.check("client.icon_export", n > 100, n + " item icons saved to " + dir);
    }

    private static java.util.List<net.minecraft.client.renderer.texture.TextureAtlasSprite> quadSpriteList(
            net.minecraft.client.renderer.item.ItemStackRenderState state) {
        java.util.List<net.minecraft.client.renderer.texture.TextureAtlasSprite> out = new java.util.ArrayList<>();
        try {
            for (var f : state.getClass().getDeclaredFields()) {
                if (!f.getType().isArray()) {
                    continue;
                }
                f.setAccessible(true);
                Object[] layers = (Object[]) f.get(state);
                for (Object layer : layers) {
                    if (layer == null) {
                        continue;
                    }
                    for (var lf : layer.getClass().getDeclaredFields()) {
                        // 26.3 keeps a layer's quads in an ItemQuads record (all / solid / translucent).
                        if (lf.getType() == net.minecraft.client.resources.model.geometry.ItemQuads.class) {
                            lf.setAccessible(true);
                            Object list = ((net.minecraft.client.resources.model.geometry.ItemQuads) lf.get(layer)).all();
                            if (list == null) {
                                continue;
                            }
                            for (Object q : (java.util.List<?>) list) {
                                if (q instanceof net.minecraft.client.resources.model.geometry.BakedQuad quad) {
                                    out.add(quad.materialInfo().sprite());
                                }
                            }
                        }
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            ServerChecks.LOG.warn("SLTEST could not read item quads", e);
        }
        return out;
    }

    /** With Aerial Hell loaded, each recoloured food's icon draws the sprite the atlas made from Aerial Hell's own texture
     *  and our palette; the sprite is saved to run/aerial/ so the test script can compare it to the approved icon. */
    private static void aerialCheck(Minecraft mc) {
        if (!net.neoforged.fml.ModList.get().isLoaded("aerialhell")) return;
        for (String[] f : new String[][] {{"candied_glowing_stick_fruit", "glowing_stick_fruit"}, {"stellar_rock_sugar", "stellar_stone_crystal"},
                {"cured_phantom_meat", "cooked_phantom_meat"}, {"cured_turtle_meat", "cooked_turtle_meat"}, {"stellar_rusk", "stellar_bread"}}) {
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse("slowlight:" + f[0]));
            var state = new net.minecraft.client.renderer.item.ItemStackRenderState();
            mc.getItemModelResolver().updateForTopItem(state, new net.minecraft.world.item.ItemStack(item), net.minecraft.world.item.ItemDisplayContext.GUI, mc.level, null, 0);
            Identifier want = Identifier.parse("aerialhell:item/" + f[1] + "_slowlight");
            var drawn = quadSprites(state);
            ServerChecks.check("client.aerial_sprite." + f[0], drawn.contains(want), f[0] + " draws " + drawn + ", wanted " + want);
            var sprite = mc.getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.ITEMS).getSprite(want).contents();
            try {
                java.nio.file.Path out = mc.gameDirectory.toPath().resolve("aerial").resolve(f[0] + ".png");
                java.nio.file.Files.createDirectories(out.getParent());
                sprite.getOriginalImage().writeToFile(out);
            } catch (java.io.IOException e) {
                ServerChecks.check("client.aerial_dump." + f[0], false, e.toString());
            }
        }
    }

    private static int turnFrame;

    private static void shot(Minecraft mc, String name) {
        String file = "sltest_" + name + ".png";
        Screenshot.grab(mc.gameDirectory, file, mc.gameRenderer.mainRenderTarget(), 1, msg -> { });
        ServerChecks.info("shot", file);
    }

    private static void stop(Minecraft mc) {
        finished = true;
        ServerChecks.LOG.info("SLTEST done");
        mc.stop();
    }
}
