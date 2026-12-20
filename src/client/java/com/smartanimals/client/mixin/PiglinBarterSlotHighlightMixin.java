package com.smartanimals.client.mixin;

import com.smartanimals.client.ClientWidgetCompat;
import com.smartanimals.client.SmoothShapes;
import com.smartanimals.client.render.PiglinBarterScreenAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.minecraft.client.gui.components.inventory.SlotWidget")
abstract class PiglinBarterSlotHighlightMixin {
    @Shadow
    @Final
    private Slot slot;

    @Shadow
    @Final
    protected static Identifier SLOT_HIGHLIGHT_BACK_SPRITE;

    @Shadow
    @Final
    protected static Identifier SLOT_HIGHLIGHT_FRONT_SPRITE;

    @Inject(method = "extractSlotHighlight", at = @At("HEAD"), cancellable = true, require = 0)
    private void smartanimals$roundSlotHighlight(
            GuiGraphicsExtractor graphics,
            Identifier sprite,
            CallbackInfo callback
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.gui.screen() instanceof PiglinBarterScreenAccess screen)) {
            return;
        }

        callback.cancel();
        AbstractWidget widget = (AbstractWidget) (Object) this;
        boolean keyboardFocus = widget.isFocused() && minecraft.getLastInputType().isKeyboard();
        boolean hovered = widget.isHovered()
                && this.slot.isHighlightable()
                && screen.isInsideRoundedSlot(
                        this.slot,
                        ClientWidgetCompat.mouseX(),
                        ClientWidgetCompat.mouseY()
                );
        if (!keyboardFocus && !hovered) {
            return;
        }

        int inset = screen.slotHighlightInset(this.slot);
        int size = screen.slotHighlightSize(this.slot);
        int radius = screen.slotHighlightRadius(this.slot);
        int x = widget.getX() + inset;
        int y = widget.getY() + inset;
        if (SLOT_HIGHLIGHT_BACK_SPRITE.equals(sprite)) {
            SmoothShapes.roundedRect(graphics, x, y, size, size, radius, 0x18D8883A);
        } else if (SLOT_HIGHLIGHT_FRONT_SPRITE.equals(sprite)) {
            SmoothShapes.roundedOutline(graphics, x, y, size, size, radius,
                    true, true, 1, 0x90D99A57);
        }
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true, require = 0)
    private void smartanimals$hideRewardWhileRolling(
            GuiGraphicsExtractor graphics,
            CallbackInfo callback
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof PiglinBarterScreenAccess screen
                && screen.shouldHideRewardSlot(this.slot)) {
            callback.cancel();
            AbstractWidget widget = (AbstractWidget) (Object) this;
            graphics.pose().pushMatrix();
            graphics.pose().translate(
                    widget.getX() + widget.getWidth() / 2.0F,
                    widget.getY() + widget.getHeight() / 2.0F
            );
            graphics.pose().rotate(screen.rewardRollRotation());
            graphics.text(minecraft.font, "?", -minecraft.font.width("?") / 2, -4, -3569091, false);
            graphics.pose().popMatrix();
        }
    }
}
