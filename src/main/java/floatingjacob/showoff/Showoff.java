package floatingjacob.showoff;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.message.v1.ServerMessageDecoratorEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;

public class Showoff implements ModInitializer {
  private static final String ITEM_MARKER = " ";
  private static final String ICON_SPACE = "   ";

  @Override
  public void onInitialize() {
    System.out.println("[Showoff] Loaded");

    ServerMessageDecoratorEvent.EVENT.register(ServerMessageDecoratorEvent.CONTENT_PHASE, (sender, message) -> {
      if (sender == null)
        return message;

      String msg = message.getString();

      int itemPos = msg.indexOf("[i]");
      int hotbarPos = msg.indexOf("[h]");

      if (itemPos == -1 && hotbarPos == -1)
        return message;

      boolean useHotbar;
      if (itemPos == -1) {
        useHotbar = true;
      } else if (hotbarPos == -1) {
        useHotbar = false;
      } else {
        useHotbar = hotbarPos < itemPos;
      }

      if (useHotbar) {
        // Hotbar replaces the entire message
        return buildHotbarMessage(sender);
      }

      ItemStack stack = sender.getMainHandItem();
      if (stack.isEmpty())
        return message;

      return buildItemMessage(msg, stack);
    });
  }

  private Component buildItemMessage(String original, ItemStack stack) {
    MutableComponent out = Component.empty();

    String[] split = original.split("\\[i\\]", 2);

    String before = split.length > 0 ? split[0] : "";
    String after = split.length > 1 ? split[1] : "";

    if (!before.isEmpty()) {
      out.append(Component.literal(before));
    }

    HoverEvent hover = new HoverEvent.ShowItem(ItemStackTemplate.fromNonEmptyStack(stack));

    out.append(Component.literal(ITEM_MARKER).setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE).withHoverEvent(hover)));

    out.append(Component.literal(ICON_SPACE));

    if (!after.isEmpty()) {
      out.append(Component.literal(after));
    }

    return out;
  }

  private Component buildHotbarMessage(ServerPlayer player) {
    MutableComponent out = Component.empty();

    for (int i = 0; i < 9; i++) {
      ItemStack stack = player.getInventory().getItem(i);

      if (stack.isEmpty()) {
        stack = new ItemStack(Items.STAINED_GLASS_PANE.gray());
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Empty Slot").withStyle(ChatFormatting.GRAY));
      }

      HoverEvent hover = new HoverEvent.ShowItem(ItemStackTemplate.fromNonEmptyStack(stack));

      out.append(Component.literal(ITEM_MARKER).setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE).withHoverEvent(hover)));

      out.append(Component.literal(ICON_SPACE));
    }

    return out;
  }
}