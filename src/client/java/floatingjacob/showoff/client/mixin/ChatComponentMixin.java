package floatingjacob.showoff.client.mixin;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
  @Shadow @Final private List<GuiMessage.Line> trimmedMessages;

  @Shadow private int chatScrollbarPos;

  @Shadow public abstract int getLinesPerPage();

  @Shadow @Final private Minecraft minecraft;

  @Shadow protected abstract double getScale();

  @Shadow protected abstract int getWidth();

  @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;ILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
      at = @At("TAIL"))
  private void
  renderIcons(GuiGraphicsExtractor graphics, Font font, int ticks, ChatComponent.DisplayMode displayMode, boolean changeCursor, CallbackInfo ci) {
    int totalLines = trimmedMessages.size();
    if (totalLines == 0)
      return;

    int mouseX = graphics.mouseX();
    int mouseY = graphics.mouseY();

    int perPage = getLinesPerPage();
    float scale = (float) getScale();

    int chatBottom = Mth.floor((float) (graphics.guiHeight() - 40) / scale);

    int messageHeight = 9;

    int entryHeight = (int) (messageHeight * (minecraft.options.chatLineSpacing().get() + 1.0D));

    int maxWidth = Mth.ceil((float) getWidth() / scale);

    graphics.pose().pushMatrix();
    graphics.pose().scale(scale, scale);
    graphics.pose().translate(4.0F, 0.0F);

    Set<GuiMessage> renderedMessages = new HashSet<>();

    List<IconRenderInfo> icons = new ArrayList<>();

    IconRenderInfo hovered = null;
    int hoveredSlot = -1;

    int start = Math.min(totalLines - chatScrollbarPos, perPage) - 1;

    for (int i = start; i >= 0; i--) {
      int lineIndex = i + chatScrollbarPos;

      if (lineIndex < 0 || lineIndex >= trimmedMessages.size())
        continue;

      GuiMessage.Line line = trimmedMessages.get(lineIndex);

      GuiMessage parent = line.parent();

      if (parent == null || renderedMessages.contains(parent))
        continue;

      List<ItemStack> items = findHoverItems(parent.content());

      if (items.isEmpty())
        continue;

      int wrappedIndex = 0;

      List<FormattedCharSequence> wrapped = parent.splitLines(font, maxWidth);

      int markerX = findHiddenMarkerX(font, parent.content());

      if (markerX < 0)
        continue;

      int entryBottom = chatBottom - i * entryHeight;

      int x = markerX;

      int y = entryBottom - messageHeight - 5;

      if (displayMode == ChatComponent.DisplayMode.BACKGROUND && ticks - parent.addedTime() >= 180)
        continue;

      IconRenderInfo info = new IconRenderInfo(items, x, y, displayMode);

      icons.add(info);

      int screenX = Mth.floor(x * scale);

      int screenY = Mth.floor(y * scale);

      int slot = getHoveredSlot(items, mouseX, mouseY, screenX, screenY, scale);

      if (slot != -1) {
        hovered = info;
        hoveredSlot = slot;
      }

      renderedMessages.add(parent);
    }

    for (IconRenderInfo info : icons) {
      if (info != hovered)
        drawIcon(graphics, font, info);
    }

    if (hovered != null) {
      drawIcon(graphics, font, hovered);

      if (hoveredSlot >= 0 && hoveredSlot < hovered.items().size()) {
        graphics.setTooltipForNextFrame(font, hovered.items().get(hoveredSlot), mouseX, mouseY);
      }
    }

    graphics.pose().popMatrix();
  }

  private int getHoveredSlot(List<ItemStack> items, int mouseX, int mouseY, int x, int y, float scale) {
    int size = items.size() == 1 ? 16 : items.size() * 20;

    if (mouseY < y || mouseY > y + 18 * scale)
      return -1;

    for (int i = 0; i < items.size(); i++) {
      int slotX = x + (int) (i * 20 * scale);

      if (mouseX >= slotX && mouseX < slotX + 18 * scale) {
        return i;
      }
    }

    return -1;
  }

  private void drawIcon(GuiGraphicsExtractor graphics, Font font, IconRenderInfo info) {
    List<ItemStack> items = info.items();

    if (items.size() == 1) {
      ItemStack stack = items.get(0);

      graphics.item(stack, info.x(), info.y());

      graphics.itemDecorations(font, stack, info.x(), info.y());

      return;
    }

    for (int i = 0; i < items.size(); i++) {
      int x = info.x() + i * 20;

      ItemStack stack = items.get(i);

      graphics.item(stack, x, info.y());

      graphics.itemDecorations(font, stack, x, info.y());
    }
  }

  private int findHiddenMarkerX(Font font, Component component) {
    int[] x = {0};
    int[] markerX = {-1};

    component.visitWithoutResult((style, text) -> {
      if (text.isEmpty())
        return Optional.empty();

      if (style.getHoverEvent() instanceof HoverEvent.ShowItem) {
        markerX[0] = x[0];
        return FormattedText.STOP_ITERATION;
      }

      x[0] += font.width(Component.literal(text).withStyle(style).getVisualOrderText());
      return Optional.empty();
    }, Style.EMPTY);

    return markerX[0];
  }

  private List<ItemStack> findHoverItems(Component component) {
    List<ItemStack> items = new ArrayList<>();

    component.visitWithoutResult((style, text) -> {
      if (!text.isEmpty() && style.getHoverEvent() instanceof HoverEvent.ShowItem showItem) {
        items.add(showItem.item().create());
      }
      return Optional.empty();
    }, Style.EMPTY);

    return items;
  }

  private record IconRenderInfo(List<ItemStack> items, int x, int y, ChatComponent.DisplayMode displayMode) {}
}