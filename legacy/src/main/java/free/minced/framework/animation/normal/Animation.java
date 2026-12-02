package free.minced.framework.animation.normal;

/**
 * @author jbk
 */
public class Animation {
    private Easing easing;
    private long duration;
    private long millis;
    private long startTime;
    private float startValue;
    private float destinationValue;
    private float value;
    private boolean finished;

    /**
     * Конструктор
     *
     * @param easing   функция, которая будет использоваться для анимации
     * @param duration продолжительность анимации в миллисекундах
     */
    public Animation(final Easing easing, final long duration) {
        this.easing = easing;
        this.startTime = System.currentTimeMillis();
        this.duration = duration;
    }

    /**
     * Обновляет анимацию.
     *
     * @param destinationValue - значение, которого достигнет анимация.
     */
    public void run(final float destinationValue) {
        this.millis = System.currentTimeMillis();
        if (this.destinationValue != destinationValue) {
            this.destinationValue = destinationValue;
            this.reset();
        } else {
            this.finished = this.millis - this.duration > this.startTime;
            if (this.finished) {
                this.value = destinationValue;
                return;
            }
        }
        final Double result = this.easing.getFunction().apply(this.getProgress());
        if (this.value > destinationValue) {
            this.value = (float) (this.startValue - (this.startValue - destinationValue) * result);
        } else {
            this.value = (float) (this.startValue + (destinationValue - this.startValue) * result);
        }
    }

    /**
     * Возвращает прогресс анимации
     *
     * @return прогресс анимации
     */
    public double getProgress() {
        return (double) (System.currentTimeMillis() - this.startTime) / (double) this.duration;
    }

    /**
     * Сбрасывает анимацию к начальному значению
     */
    public void reset() {
        this.startTime = System.currentTimeMillis();
        this.startValue = value;
        this.finished = false;
    }

    public Number getNumberValue() {
        return value;
    }

    public Easing getEasing() {
        return this.easing;
    }

    public long getDuration() {
        return this.duration;
    }

    public long getMillis() {
        return this.millis;
    }

    public long getStartTime() {
        return this.startTime;
    }

    public float getStartValue() {
        return this.startValue;
    }

    public float getDestinationValue() {
        return this.destinationValue;
    }

    public float getValue() {
        return this.value;
    }

    public boolean isFinished() {
        return this.finished;
    }

    public void setEasing(Easing easing) {
        this.easing = easing;
    }

    public void setDuration(long duration) {
        this.duration = duration;
    }

    public void setMillis(long millis) {
        this.millis = millis;
    }

    public void setStartTime(long startTime) {
        this.startTime = startTime;
    }

    public void setStartValue(float startValue) {
        this.startValue = startValue;
    }

    public void setDestinationValue(float destinationValue) {
        this.destinationValue = destinationValue;
    }

    public void setValue(float value) {
        this.value = value;
    }

    public void setFinished(boolean finished) {
        this.finished = finished;
    }
}
