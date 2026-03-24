import java.awt.Color;

public class Car {
    private int x;
    private int y;
    private final Color color;
    private final int size;
    private final int number;
    private int rotation = 0; // 旋转角度，0-360度
    private static final int SPEED = 5;
    private static final int BASE_SIZE = 18;
    private static final int ROTATION_SPEED = 15; // 旋转速度（度）

    public Car(int x, int y, Color color, int size, int number) {
        this.x = x;
        this.y = y;
        this.color = color;
        this.size = size;
        this.number = number;
    }

    public int getRotation() {
        return rotation;
    }

    public void rotateLeft() {
        rotation = (rotation - ROTATION_SPEED + 360) % 360;
    }

    public void rotateRight() {
        rotation = (rotation + ROTATION_SPEED) % 360;
    }

    public int getNumber() {
        return number;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Color getColor() {
        return color;
    }

    public int getSize() {
        return size;
    }

    public void moveUp() {
        y -= SPEED;
    }

    public void moveDown() {
        y += SPEED;
    }

    public void moveLeft() {
        x -= SPEED;
    }

    public void moveRight() {
        x += SPEED;
    }

    public boolean isColliding(Car other) {
        return x < other.x + other.size &&
               x + size > other.x &&
               y < other.y + other.size &&
               y + size > other.y;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }
}