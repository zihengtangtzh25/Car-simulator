import java.io.*;
import java.net.*;

public class GameClient {
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String serverAddress;
    private int port;
    private boolean connected = false;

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
            System.out.println("成功连接到服务器: " + serverAddress);
            return true;
        } catch (IOException e) {
            System.out.println("连接服务器失败: " + e.getMessage());
            return false;
        }
    }

    public void sendCarSync(int carId, int x, int y, int rotation) {
        if (connected && out != null) {
            try {
                CarSyncMessage message = new CarSyncMessage(carId, x, y, rotation);
                out.writeObject(message);
                out.flush();
            } catch (IOException e) {
                System.out.println("发送同步消息失败: " + e.getMessage());
            }
        }
    }

    public CarSyncMessage receiveMessage() {
        if (connected && in != null) {
            try {
                Object obj = in.readObject();
                if (obj instanceof CarSyncMessage) {
                    return (CarSyncMessage) obj;
                }
            } catch (IOException | ClassNotFoundException e) {
                System.out.println("接收消息失败: " + e.getMessage());
                connected = false;
            }
        }
        return null;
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
}
