package com.smartanimals.ai;

import com.mojang.blaze3d.platform.NativeImage;
import com.smartanimals.client.ClientWidgetCompat;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

final class PiglinBarterBackdrop {
    private static final int WIDTH = 204;
    private static final int HEIGHT = 237;
    private static final Identifier RESOURCE_ID =
            Identifier.fromNamespaceAndPath(
                    "smartanimals",
                    "textures/gui/piglin_barter_real_bastion.png"
            );
    private static final Identifier TEXTURE_ID =
            Identifier.fromNamespaceAndPath(
                    "smartanimals",
                    "piglin_barter_real_bastion"
            );
    private static boolean registered;

    private PiglinBarterBackdrop() {
    }

    static void render(GuiGraphicsExtractor graphics, int left, int top) {
        ensureTexture();
        graphics.blit(TEXTURE_ID, left + 8, top + 8, left + 212, top + 245,
                0.0F, 1.0F, 0.0F, 1.0F);
    }

    private static void ensureTexture() {
        if (registered) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        BufferedImage backdrop = loadTexture(minecraft);
        if (backdrop.getWidth() != WIDTH || backdrop.getHeight() != HEIGHT) {
            throw new IllegalStateException(
                    "Piglin barter backdrop must be " + WIDTH + "x" + HEIGHT
            );
        }

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(backdrop, "png", output)) {
                throw new IllegalStateException("PNG writer is unavailable");
            }
            NativeImage image = NativeImage.read(output.toByteArray());
            ClientWidgetCompat.registerGeneratedTexture(
                    minecraft,
                    TEXTURE_ID,
                    image
            );
            registered = true;
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to load the real Bastion backdrop",
                    e
            );
        }
    }

    private static BufferedImage loadTexture(Minecraft minecraft) {
        try {
            Resource resource =
                    minecraft.getResourceManager().getResourceOrThrow(RESOURCE_ID);
            try (InputStream input = resource.open()) {
                BufferedImage image = ImageIO.read(input);
                if (image == null) {
                    throw new IllegalStateException(
                            "Invalid Bastion backdrop: " + RESOURCE_ID
                    );
                }
                return image;
            }
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to load Bastion backdrop: " + RESOURCE_ID,
                    e
            );
        }
    }
}
