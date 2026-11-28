package dev.editable;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.editable.net.EditPayloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Editable implements ModInitializer {
	public static final String MOD_ID = "editable";
	public static final Logger LOG = LoggerFactory.getLogger("Editable");

	public static final ResourceKey<Item> WAND_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "editing_wand"));
	public static final Item EDITING_WAND = new EditWandItem(new Item.Properties().setId(WAND_KEY).stacksTo(1).rarity(Rarity.EPIC).fireResistant());

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.ITEM, WAND_KEY, EDITING_WAND);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out -> out.accept(EDITING_WAND));

		PayloadTypeRegistry.serverboundPlay().register(EditPayloads.Request.TYPE, EditPayloads.Request.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(EditPayloads.Apply.TYPE, EditPayloads.Apply.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(EditPayloads.Data.TYPE, EditPayloads.Data.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(EditPayloads.Request.TYPE, (p, ctx) -> {
			ServerPlayer player = ctx.player();
			if (!EditService.canEdit(player, ctx.server())) { deny(player); return; }
			ServerPlayNetworking.send(player, new EditPayloads.Data(EditService.build(player, p.entityId(), p.tab())));
		});
		ServerPlayNetworking.registerGlobalReceiver(EditPayloads.Apply.TYPE, (p, ctx) -> {
			ServerPlayer player = ctx.player();
			if (!EditService.canEdit(player, ctx.server())) { deny(player); return; }
			String err = EditService.apply(player, p.entityId(), p.tab(), p.key(), p.value());
			if (err != null) player.sendSystemMessage(Component.literal("[Editable] " + err));
			ServerPlayNetworking.send(player, new EditPayloads.Data(EditService.build(player, p.entityId(), p.tab())));
		});

		ServerLifecycleEvents.SERVER_STARTED.register(WorldSettings::load);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> WorldSettings.reset());
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> TypeRules.onLoad(entity));
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.COPY_FROM.register(Respawn::copy);

		// Backup command (you never need it: the key and the wand do everything)
		CommandRegistrationCallback.EVENT.register((dispatcher, ctx, sel) -> dispatcher.register(Commands.literal("editable")
				.then(Commands.literal("set")
						.then(Commands.argument("tab", StringArgumentType.word())
								.then(Commands.argument("key", StringArgumentType.string())
										.then(Commands.argument("value", StringArgumentType.greedyString())
												.executes(c -> {
													ServerPlayer player = c.getSource().getPlayerOrException();
													if (!EditService.canEdit(player, c.getSource().getServer())) { deny(player); return 0; }
													String err = EditService.apply(player, -1, StringArgumentType.getString(c, "tab"),
															StringArgumentType.getString(c, "key"), StringArgumentType.getString(c, "value"));
													c.getSource().sendSystemMessage(Component.literal(err == null ? "[Editable] Done" : "[Editable] " + err));
													return err == null ? 1 : 0;
												})))))
				.then(Commands.literal("wand").executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					if (!EditService.canEdit(player, c.getSource().getServer())) { deny(player); return 0; }
					player.getInventory().add(EDITING_WAND.getDefaultInstance());
					return 1;
				}))));

		LOG.info("Editable loaded: press ` (or use the Editing Wand) to edit anything.");
	}

	private static void deny(ServerPlayer p) {
		p.sendSystemMessage(Component.literal("[Editable] You need operator permission on this server to edit things."));
	}
}
