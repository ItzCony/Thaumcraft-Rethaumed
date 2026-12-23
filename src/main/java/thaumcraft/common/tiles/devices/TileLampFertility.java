package thaumcraft.common.tiles.devices;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileLampFertility: every 15 seconds, five desiderium make two animals of a kind fall in love. */
public class TileLampFertility extends TileLampEssentia {
    private static final int MAX_CHARGES = 10;
    /** For a pair; 1.12 also took it from two charges, down to -3. */
    private static final int COST = 5;
    private static final int RANGE = 7;
    /** No more love where so many of a kind already live. */
    private static final int MAX_ANIMALS = 9;

    private int count;

    public TileLampFertility(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAMP_FERTILITY.get(), Aspect.DESIRE, 0, pos, state);
    }

    @Override
    protected int suction() {
        return 128 - this.charges * 10;
    }

    @Override
    public void tick(ServerLevel level) {
        boolean powered = level.hasNeighborSignal(this.worldPosition);
        if (this.charges < MAX_CHARGES) {
            if (this.drawEssentia()) {
                this.charges++;
                this.sync();
            }
            if (this.charges <= 1) {
                this.setLit(false);
            } else if (!powered) {
                this.setLit(true);
            }
        }
        if (!powered && this.charges >= COST && this.count++ % 300 == 0) {
            this.updateAnimals(level);
        }
    }

    private void updateAnimals(ServerLevel level) {
        List<Animal> animals = level.getEntitiesOfClass(Animal.class, new AABB(this.worldPosition).inflate(RANGE));
        for (Animal animal : animals) {
            if (!isReady(animal)) {
                continue;
            }
            List<Animal> kind = animals.stream().filter(other -> other.getClass() == animal.getClass()).toList();
            List<Animal> pair = kind.stream().filter(TileLampFertility::isReady).limit(2).toList();
            if (kind.size() <= MAX_ANIMALS && pair.size() == 2) {
                this.charges -= COST;
                this.setChanged();
                pair.forEach(lover -> lover.setInLove(null));
                return;
            }
        }
    }

    private static boolean isReady(Animal animal) {
        return animal.getAge() == 0 && !animal.isInLove();
    }
}
