package thaumcraft.common.items.casters.foci;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import thaumcraft.api.casters.FocusMod;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;

/** Port of 1.12.2 FocusModScatter: one trajectory becomes many, each weaker. */
public class FocusModScatter extends FocusMod {
    @Override
    public String getResearch() {
        return "FOCUSSCATTER";
    }

    @Override
    public String getKey() {
        return "thaumcraft.SCATTER";
    }

    @Override
    public int getComplexity() {
        return (int) Math.max(2.0F, 2.0F * (this.getSettingValue("forks") - this.getSettingValue("cone") / 45.0F));
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {
                new NodeSetting("forks", "focus.scatter.forks", new NodeSetting.NodeSettingIntRange(2, 10)),
                new NodeSetting("cone", "focus.scatter.cone", new NodeSetting.NodeSettingIntList(new int[] {10, 30, 60, 90, 180, 270, 360},
                        new String[] {"10", "30", "60", "90", "180", "270", "360"}))};
    }

    @Override
    public EnumSupplyType[] mustBeSupplied() {
        return new EnumSupplyType[] {EnumSupplyType.TRAJECTORY};
    }

    @Override
    public EnumSupplyType[] willSupply() {
        return new EnumSupplyType[] {EnumSupplyType.TRAJECTORY};
    }

    @Override
    public Trajectory[] supplyTrajectories() {
        if (this.getParent() == null) {
            return new Trajectory[0];
        }
        List<Trajectory> forks = new ArrayList<>();
        Trajectory[] whole = this.getParent().supplyTrajectories();
        RandomSource random = this.getPackage().world.getRandom();
        float spread = 0.0075F * this.getSettingValue("cone");
        for (int i = 0; whole != null && i < whole.length; i++) {
            for (int fork = 0; fork < this.getSettingValue("forks"); fork++) {
                forks.add(new Trajectory(whole[i].source(), whole[i].direction().normalize().add(random.nextGaussian() * spread,
                        random.nextGaussian() * spread, random.nextGaussian() * spread).normalize()));
            }
        }
        return forks.toArray(Trajectory[]::new);
    }

    @Override
    public float getPowerMultiplier() {
        return 1.0F / (this.getSettingValue("forks") / 2.0F);
    }

    @Override
    public boolean execute() {
        return true;
    }

    @Override
    public boolean isExclusive() {
        return true;
    }
}
