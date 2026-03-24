import java.io.Serializable;

public class CarSyncMessage implements Serializable {
    private int carId;
    private int x;
    private int y;
    private int rotation;
    private long timestamp;

    public CarSyncMessage(int carId, int x, int y, int rotation) {
        this.carId = carId;
        this.x = x;
        this.y = y;
        this.rotation = rotation;
        this.timestamp = System.currentTimeMillis();
    }

    public int getCarId() {
        return carId;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getRotation() {
        return rotation;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
