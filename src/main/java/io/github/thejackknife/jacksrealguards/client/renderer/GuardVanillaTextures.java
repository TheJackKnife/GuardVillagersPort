package io.github.thejackknife.jacksrealguards.client.renderer;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.thejackknife.jacksrealguards.JacksRealGuards;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Guards are drawn with the game's own built-in villager textures, read from the vanilla pack
 * (the player's Minecraft jar) instead of the resource-pack stack. Resource packs such as
 * Fresh Animations replace villager.png with a faceless skin because they draw the eyes as
 * separate model parts; guards don't get those parts, so they would render without a face.
 * No Mojang files are shipped in this mod: the images are read at runtime and registered
 * under a guardvillagers: id. If a file can't be read, the normal minecraft: id is used.
 * The textures are DynamicTextures, which the TextureManager keeps across resource reloads.
 */
public final class GuardVanillaTextures {
    private static final Logger LOGGER = LoggerFactory.getLogger("guardvillagers");
    private static final Map<Identifier, Identifier> CACHE = new HashMap<>();

    private GuardVanillaTextures() {
    }

    /** @param vanillaPath a path in the minecraft namespace, e.g. "textures/entity/villager/villager.png" */
    public static Identifier get(String vanillaPath) {
        Identifier vanillaId = Identifier.withDefaultNamespace(vanillaPath);
        return CACHE.computeIfAbsent(vanillaId, GuardVanillaTextures::load);
    }

    private static Identifier load(Identifier vanillaId) {
        Minecraft mc = Minecraft.getInstance();
        try {
            IoSupplier<InputStream> resource = mc.getVanillaPackResources().fullResources().getResource(PackType.CLIENT_RESOURCES, vanillaId);
            if (resource == null) {
                LOGGER.warn("Vanilla texture {} not found; using the resource-pack version", vanillaId);
                return vanillaId;
            }
            NativeImage image;
            try (InputStream in = resource.get()) {
                image = NativeImage.read(in);
            }
            Identifier id = JacksRealGuards.id("vanilla/" + vanillaId.getPath());
            mc.getTextureManager().register(id, new DynamicTexture(id::toString, image));
            return id;
        } catch (Exception e) {
            LOGGER.warn("Could not load vanilla texture {}; using the resource-pack version", vanillaId, e);
            return vanillaId;
        }
    }
}
