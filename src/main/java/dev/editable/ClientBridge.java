package dev.editable;

import java.util.function.IntConsumer;

/** Lets common code (the wand item) open the client editor without loading client classes on servers. */
public final class ClientBridge {
	/** Called with an entity id to edit, or -1 for "you / held item / world". Set by the client initializer. */
	public static volatile IntConsumer opener = id -> {};

	public static void open(int entityId) { opener.accept(entityId); }
}
