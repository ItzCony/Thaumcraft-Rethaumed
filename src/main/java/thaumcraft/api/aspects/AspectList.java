package thaumcraft.api.aspects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * Port of 1.12.2 thaumcraft.api.aspects.AspectList. Mutable, insertion ordered.
 * <p>
 * NBT read/write is replaced by {@link #CODEC} (same shape as the old "Aspects" tag list: {key, amount}) and
 * {@link #STREAM_CODEC}. When an AspectList is stored as a data component it must not be mutated afterwards -
 * always {@link #copy()} first (see ItemTCEssentiaContainer).
 */
public class AspectList {
    public LinkedHashMap<Aspect, Integer> aspects = new LinkedHashMap<>();

    private record Entry(Aspect key, int amount) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Aspect.CODEC.fieldOf("key").forGetter(Entry::key),
                Codec.INT.fieldOf("amount").forGetter(Entry::amount)).apply(i, Entry::new));
    }

    public static final Codec<AspectList> CODEC = Entry.CODEC.listOf().xmap(AspectList::fromEntries, AspectList::toEntries);

    public static final StreamCodec<ByteBuf, AspectList> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public AspectList decode(ByteBuf buf) {
            AspectList out = new AspectList();
            int n = ByteBufCodecs.VAR_INT.decode(buf);
            for (int i = 0; i < n; i++) {
                Aspect a = Aspect.STREAM_CODEC.decode(buf);
                int amount = ByteBufCodecs.VAR_INT.decode(buf);
                if (a != null) {
                    out.add(a, amount);
                }
            }
            return out;
        }

        @Override
        public void encode(ByteBuf buf, AspectList list) {
            ByteBufCodecs.VAR_INT.encode(buf, list.aspects.size());
            for (Map.Entry<Aspect, Integer> e : list.aspects.entrySet()) {
                Aspect.STREAM_CODEC.encode(buf, e.getKey());
                ByteBufCodecs.VAR_INT.encode(buf, e.getValue());
            }
        }
    };

    private static AspectList fromEntries(List<Entry> entries) {
        AspectList out = new AspectList();
        for (Entry e : entries) {
            out.add(e.key(), e.amount());
        }
        return out;
    }

    private static List<Entry> toEntries(AspectList list) {
        List<Entry> out = new ArrayList<>(list.aspects.size());
        list.aspects.forEach((a, n) -> {
            if (a != null) {
                out.add(new Entry(a, n));
            }
        });
        return out;
    }


    /** The aspects of an item. */
    public AspectList(ItemStack stack) {
        AspectList temp = AspectHelper.getObjectAspects(stack);
        if (temp != null) {
            this.add(temp);
        }
    }

    public AspectList() {
    }

    public AspectList copy() {
        AspectList out = new AspectList();
        for (Aspect a : this.getAspects()) {
            out.add(a, this.getAmount(a));
        }
        return out;
    }

    public int size() {
        return this.aspects.size();
    }

    public int visSize() {
        int q = 0;
        for (Aspect as : this.aspects.keySet()) {
            q += this.getAmount(as);
        }
        return q;
    }

    public Aspect[] getAspects() {
        return this.aspects.keySet().toArray(new Aspect[0]);
    }

    public Aspect[] getAspectsSortedByName() {
        Aspect[] out = this.getAspects();
        java.util.Arrays.sort(out, (e1, e2) -> e1 == null || e2 == null ? 0 : e1.getTag().compareTo(e2.getTag()));
        return out;
    }

    /** Highest amount first; stable for equal amounts (like the 1.12 bubble sort). */
    public Aspect[] getAspectsSortedByAmount() {
        Aspect[] out = this.getAspects();
        java.util.Arrays.sort(out, (e1, e2) -> Integer.compare(this.getAmount(e2), this.getAmount(e1)));
        return out;
    }

    public int getAmount(Aspect key) {
        Integer v = this.aspects.get(key);
        return v == null ? 0 : v;
    }

    public boolean reduce(Aspect key, int amount) {
        if (this.getAmount(key) >= amount) {
            int am = this.getAmount(key) - amount;
            this.aspects.put(key, am);
            return true;
        } else {
            return false;
        }
    }

    public AspectList remove(Aspect key, int amount) {
        int am = this.getAmount(key) - amount;
        if (am <= 0) {
            this.aspects.remove(key);
        } else {
            this.aspects.put(key, am);
        }
        return this;
    }

    public AspectList remove(Aspect key) {
        this.aspects.remove(key);
        return this;
    }

    public AspectList add(Aspect aspect, int amount) {
        if (this.aspects.containsKey(aspect)) {
            amount += this.aspects.get(aspect);
        }
        this.aspects.put(aspect, amount);
        return this;
    }

    public AspectList merge(Aspect aspect, int amount) {
        if (this.aspects.containsKey(aspect)) {
            int oldamount = this.aspects.get(aspect);
            if (amount < oldamount) {
                amount = oldamount;
            }
        }
        this.aspects.put(aspect, amount);
        return this;
    }

    public AspectList add(AspectList in) {
        for (Aspect a : in.getAspects()) {
            this.add(a, in.getAmount(a));
        }
        return this;
    }

    public AspectList remove(AspectList in) {
        for (Aspect a : in.getAspects()) {
            this.remove(a, in.getAmount(a));
        }
        return this;
    }

    public AspectList merge(AspectList in) {
        for (Aspect a : in.getAspects()) {
            this.merge(a, in.getAmount(a));
        }
        return this;
    }

    /** Needed because AspectLists are stored as item data components (stack equality / stacking). */
    @Override
    public boolean equals(Object o) {
        return o instanceof AspectList other && this.aspects.equals(other.aspects);
    }

    @Override
    public int hashCode() {
        return this.aspects.hashCode();
    }

    @Override
    public String toString() {
        return "AspectList" + this.aspects;
    }
}
