import java.io.*;
import java.net.*;

public class GameClient {
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String serverAddress;
    private int port;
    private int playerId;
    private boolean connected = false;
    private CarState[] lastCarStates = new CarState[4];

    public GameClient(String serverAddress, int port) {
        this.serverAddress = serverAddress;
        this.port = port;
    }

    public boolean connect() {
        try {
            socket = new Socket(serverAddress, port);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());
            connected = true;
            playerId = -1;
            System.out.println("成功连接到服务器: " + serverAddress);
            return true;
        } catch (IOException e) {
            System.out.println("连接服务器失败: " + e.getMessage());
            return false;
        }
    }

    public void sendCarState(CarState state) {
        if (connected && out != null) {
            try {
                out.writeObject(state);
                out.flush();
            } catch (IOException e) {
                System.out.println("发送状态失败: " + e.getMessage());
            }
        }
    }

    public void sendControlRequest(int carId) {
        if (connected && out != null) {
            try {
                ControlRequest request = new ControlRequest(playerId, carId);
                out.writeObject(request);
                out.flush();
            } catch (IOException e) {
                System.out.println("发送控制请求失败: " + e.getMessage());
            }
        }
    }

    public CarState[] receiveCarStates() {
        if (connected && in != null) {
            try {
                Object obj = in.readObject();
                if (obj instanceof CarState[]) {
                    lastCarStates = (CarState[]) obj;
                    return lastCarStates;
                }
            } catch (IOException | ClassNotFoundException e) {
                System.out.println("接收状态失败: " + e.getMessage());
                connected = false;
            }
        }
        return lastCarStates;
    }

    public void disconnect() {
        connected = false;
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public int getPlayerId() {
        return playerId;
    }

    public void setPlayerId(int playerId) {
        this.playerId = playerId;
    }
}
