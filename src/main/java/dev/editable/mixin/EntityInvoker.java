package dev.editable.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(Entity.class)
public interface EntityInvoker {
	@Invoker("collideWithShapes")
	static Vec3 editable$collideWithShapes(Vec3 movement, AABB box, List<VoxelShape> shapes) { throw new AssertionError(); }
}
