package campusnav;

/** A float that glides toward a target each time it is read (screens repaint at ~60 fps). */
public final class Anim {
    private float value, target;
    private final float speed;
    private long last;

    public Anim(float start, float speed) {
        this.value = start;
        this.target = start;
        this.speed = speed;
    }

    public void to(float t) { target = t; }
    public void set(float v) { value = target = v; }
    public float target() { return target; }

    public float get() {
        long now = System.nanoTime();
        if (last == 0) last = now;
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        value += (target - value) * Math.min(1f, dt * speed);
        if (Math.abs(target - value) < 0.0005f) value = target;
        return value;
    }
}
