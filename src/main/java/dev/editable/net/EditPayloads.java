package dev.editable.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The three messages between the editor screen and the server. */
public final class EditPayloads {
	private static final int MAX = 1 << 21;

	/** Client asks for the editor data. tab: "target", "you", "item", "world", "rules". */
	public record Request(int entityId, String tab) implements CustomPacketPayload {
		public static final Type<Request> TYPE = new Type<>(Identifier.fromNamespaceAndPath("editable", "request"));
		public static final StreamCodec<FriendlyByteBuf, Request> CODEC = StreamCodec.ofMember(
				(p, b) -> { b.writeVarInt(p.entityId); b.writeUtf(p.tab, 64); },
				b -> new Request(b.readVarInt(), b.readUtf(64)));
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Client changes one value. */
	public record Apply(int entityId, String tab, String key, String value) implements CustomPacketPayload {
		public static final Type<Apply> TYPE = new Type<>(Identifier.fromNamespaceAndPath("editable", "apply"));
		public static final StreamCodec<FriendlyByteBuf, Apply> CODEC = StreamCodec.ofMember(
				(p, b) -> { b.writeVarInt(p.entityId); b.writeUtf(p.tab, 64); b.writeUtf(p.key, 512); b.writeUtf(p.value, 4096); },
				b -> new Apply(b.readVarInt(), b.readUtf(64), b.readUtf(512), b.readUtf(4096)));
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Server sends everything editable for a tab, as JSON. */
	public record Data(String json) implements CustomPacketPayload {
		public static final Type<Data> TYPE = new Type<>(Identifier.fromNamespaceAndPath("editable", "data"));
		public static final StreamCodec<FriendlyByteBuf, Data> CODEC = StreamCodec.ofMember(
				(p, b) -> b.writeUtf(p.json, MAX), b -> new Data(b.readUtf(MAX)));
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}
}
