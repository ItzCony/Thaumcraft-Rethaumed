package thaumcraft.client.fx;

import net.minecraft.client.multiplayer.ClientLevel;

/** Port of 1.12.2 FXVent2: a puff that goes where it is sent, in slightly different shades, and grows faster. */
public class FXVent2 extends FXVent {
    public FXVent2(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, int color, float scale) {
        super(level, x, y, z, xd, yd, zd, color, scale);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.setColor(this.shade(this.red), this.shade(this.green), this.shade(this.blue));
        this.rise = this.random.nextGaussian() * 0.0075;
        this.growth = 1.2F;
    }

    private float shade(float color) {
        return (float) Math.clamp(color + this.random.nextGaussian() * 0.05, 0.0, 1.0);
    }
}
