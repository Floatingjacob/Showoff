package floatingjacob.showoff.client.mixin;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
  @Shadow protected EditBox input;

  @Unique private static final String ITEM_MARKER = "[i]";

  @Unique private static final String HOTBAR_MARKER = "[h]";

  @Unique private static final String ITEM_REPLACEMENT = "    ";

  @Unique private static final String HOTBAR_REPLACEMENT = "                                        ";

  @Unique private static final int ICON_SIZE = 16;

  @Unique private static final int HOTBAR_SPACING = 18;

  @Inject(method = "init", at = @At("TAIL"))
  private void showoff$addFormatter(CallbackInfo ci) {
    if (input == null)
      return;

    input.addFormatter((text, offset) -> {
      if (text == null || text.isEmpty())
        return null;

      String rendered = text;

      int itemPos = text.indexOf(ITEM_MARKER);
      int hotbarPos = text.indexOf(HOTBAR_MARKER);

      if (itemPos != -1 && (hotbarPos == -1 || itemPos < hotbarPos)) {
        rendered = text.substring(0, itemPos) + ITEM_REPLACEMENT + text.substring(itemPos + ITEM_MARKER.length());

      } else if (hotbarPos != -1) {
        rendered = text.substring(0, hotbarPos) + HOTBAR_REPLACEMENT + text.substring(hotbarPos + HOTBAR_MARKER.length());
      }

      return Minecraft.getInstance().font.split(FormattedText.of(rendered), Integer.MAX_VALUE).get(0);
    });
  }

  @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"))
  private void showoff$renderPreview(GuiGraphicsExtractor graphics, CallbackInfo ci) {
    Minecraft minecraft = Minecraft.getInstance();

    if (minecraft == null || minecraft.player == null || input == null)
      return;

    int mouseX = graphics.mouseX();
    int mouseY = graphics.mouseY();

    String text = input.getValue();

    if (text == null)
      return;

    Font font = minecraft.font;

    int baseX = input.getX();
    int baseY = input.getY() - 7;

    int itemPos = text.indexOf(ITEM_MARKER);
    int hotbarPos = text.indexOf(HOTBAR_MARKER);

    // Hotbar preview

    if (hotbarPos != -1 && (itemPos == -1 || hotbarPos < itemPos)) {
      String before = text.substring(0, hotbarPos);

      int iconX = baseX + font.width(before);
      int iconY = baseY;

      for (int slot = 0; slot < 9; slot++) {
        ItemStack stack = minecraft.player.getInventory().getItem(slot);

        if (stack.isEmpty()) {
          stack = new ItemStack(Items.STAINED_GLASS_PANE.gray());
          stack.set(DataComponents.CUSTOM_NAME, Component.literal("Empty Slot").withStyle(ChatFormatting.GRAY));
        }

        int x = iconX + slot * HOTBAR_SPACING;

        graphics.item(stack, x, iconY);
        graphics.itemDecorations(font, stack, x, iconY);

        if (mouseX >= x && mouseX < x + ICON_SIZE && mouseY >= iconY && mouseY < iconY + ICON_SIZE) {
          graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY);
        }
      }

      return;
    }

    // Single item preview

    if (itemPos == -1)
      return;

    ItemStack held = minecraft.player.getMainHandItem();

    if (held.isEmpty())
      return;

    String before = text.substring(0, itemPos);

    int iconX = baseX + font.width(before);

    int iconY = baseY;

    graphics.item(held, iconX, iconY);

    graphics.itemDecorations(font, held, iconX, iconY);

    if (mouseX >= iconX && mouseX < iconX + ICON_SIZE && mouseY >= iconY && mouseY < iconY + ICON_SIZE) {
      graphics.setTooltipForNextFrame(font, held, mouseX, mouseY);
    }
  }
}