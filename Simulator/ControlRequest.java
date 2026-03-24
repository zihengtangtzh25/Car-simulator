import java.io.Serializable;

public class ControlRequest implements Serializable {
    private int playerId;
    private int carId;

    public ControlRequest(int playerId, int carId) {
        this.playerId = playerId;
        this.carId = carId;
    }

    public int getPlayerId() {
        return playerId;
    }

    public int getCarId() {
        return carId;
    }
}
