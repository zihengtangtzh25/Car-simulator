import java.io.Serializable;

public class CarState implements Serializable {
    private int carId;
    private int x;
    private int y;
    private int rotation;

    public CarState(int carId, int x, int y, int rotation) {
        this.carId = carId;
        this.x = x;
        this.y = y;
        this.rotation = rotation;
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

    public void setX(int x) {
        this.x = x;
    }

    public void setY(int y) {
        this.y = y;
    }

    public void setRotation(int rotation) {
        this.rotation = rotation;
    }
}
