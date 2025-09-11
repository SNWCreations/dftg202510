package snw.mods.dftg202510;

import org.jetbrains.annotations.Range;

public class Delayer {
    private @Range(from = 1, to = Integer.MAX_VALUE) int delay;
    private int current;

    public boolean reached() {
        boolean ret = ++current >= delay;
        if (ret) {
            current = 0;
        }
        return ret;
    }

    public void setDelay(int delay) {
        this.delay = delay;
    }
}
