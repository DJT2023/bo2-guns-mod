package com.example.bo2guns;

import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public class GunItem extends Item {
    private final float damage, spread;
    private final int delay, mag, range, pellets, reload;

    public GunItem(Settings settings, float damage, int delay, int mag, int range,
                   int pellets, float spread, int reload) {
        super(settings);
        this.damage = damage;
        this.delay = delay;
        this.mag = mag;
        this.range = range;
        this.pellets = pellets;
        this.spread = spread;
        this.reload = reload;
    }

    // Item damage counts the shots fired, so the durability bar doubles as an ammo bar.
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (player.getItemCooldownManager().isCoolingDown(this)) return TypedActionResult.fail(stack);

        boolean empty = stack.getDamage() >= mag;
        if (empty || (player.isSneaking() && stack.getDamage() > 0)) {
            if (!world.isClient) reload(world, player, stack);
            return TypedActionResult.consume(stack);
        }

        if (!world.isClient) {
            for (int i = 0; i < pellets; i++) shoot((ServerWorld) world, player);
            stack.setDamage(stack.getDamage() + 1);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, SoundCategory.PLAYERS,
                    1.5f, delay > 15 ? 0.6f : 1.4f);
        }
        player.getItemCooldownManager().set(this, delay);
        return TypedActionResult.consume(stack);
    }

    private void reload(World world, PlayerEntity player, ItemStack gun) {
        if (!player.isCreative()) {
            ItemStack ammo = ItemStack.EMPTY;
            for (int i = 0; i < player.getInventory().size(); i++) {
                if (player.getInventory().getStack(i).isOf(Bo2Guns.AMMO)) {
                    ammo = player.getInventory().getStack(i);
                    break;
                }
            }
            if (ammo.isEmpty()) {
                player.sendMessage(Text.literal("No ammo!"), true);
                return;
            }
            ammo.decrement(1);
        }
        gun.setDamage(0);
        player.getItemCooldownManager().set(this, reload);
        player.sendMessage(Text.literal("Reloading..."), true);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.PLAYERS, 1f, 1.5f);
    }

    private void shoot(ServerWorld world, PlayerEntity player) {
        Vec3d start = player.getEyePos();
        Vec3d dir = player.getRotationVec(1f).add(
                world.random.nextGaussian() * spread,
                world.random.nextGaussian() * spread,
                world.random.nextGaussian() * spread).normalize();
        Vec3d end = start.add(dir.multiply(range));

        HitResult block = world.raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        end = block.getPos();

        Box box = new Box(start, end).expand(1);
        EntityHitResult hit = ProjectileUtil.raycast(player, start, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(),
                start.squaredDistanceTo(end));
        if (hit != null) {
            end = hit.getPos();
            hit.getEntity().timeUntilRegen = 0; // let rapid fire and pellets all land
            hit.getEntity().damage(world.getDamageSources().playerAttack(player), damage);
        }

        double length = start.distanceTo(end);
        for (double d = 2; d < length; d += 2) {
            Vec3d p = start.add(dir.multiply(d));
            world.spawnParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.literal("Ammo: " + Math.max(0, mag - stack.getDamage()) + "/" + mag));
        tooltip.add(Text.literal("Sneak + right click to reload"));
    }
}
