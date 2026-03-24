import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class GameServer {
    private ServerSocket serverSocket;
    private List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private CarState[] carStates = new CarState[4];
    private int port = 8888;
    private boolean running = true;

    public GameServer(int port) {
        this.port = port;
        for (int i = 0; i < 4; i++) {
            carStates[i] = new CarState(i + 1, 20 + (i % 2) * 30, 20 + (i / 2) * 30, 0);
        }
    }

    public void start() {
        try {
            serverSocket = new ServerSocket(port);
            System.out.println("服务器启动成功，监听端口: " + port);
            System.out.println("等待客户端连接...");

            while (running) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("新客户端连接: " + clientSocket.getInetAddress());
                ClientHandler handler = new ClientHandler(clientSocket, clients.size());
                clients.add(handler);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            if (running) {
                e.printStackTrace();
            }
        }
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
            for (ClientHandler client : clients) {
                client.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void broadcastCarStates() {
        for (ClientHandler client : clients) {
            client.sendCarStates(carStates);
        }
    }

    private class ClientHandler implements Runnable {
        private Socket socket;
        private ObjectOutputStream out;
        private ObjectInputStream in;
        private int playerId;

        public ClientHandler(Socket socket, int playerId) {
            this.socket = socket;
            this.playerId = playerId;
            try {
                out = new ObjectOutputStream(socket.getOutputStream());
                in = new ObjectInputStream(socket.getInputStream());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        @Override
        public void run() {
            try {
                while (running) {
                    Object obj = in.readObject();
                    if (obj instanceof CarState) {
                        CarState state = (CarState) obj;
                        int carId = state.getCarId();
                        if (carId >= 1 && carId <= 4) {
                            carStates[carId - 1] = state;
                            broadcastCarStates();
                        }
                    } else if (obj instanceof ControlRequest) {
                        ControlRequest request = (ControlRequest) obj;
                        System.out.println("玩家 " + request.getPlayerId() + " 请求控制车辆 " + request.getCarId());
                    }
                }
            } catch (IOException | ClassNotFoundException e) {
                System.out.println("客户端断开连接: " + socket.getInetAddress());
            } finally {
                close();
            }
        }

        public void sendCarStates(CarState[] states) {
            try {
                out.writeObject(states);
                out.flush();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        public void close() {
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (socket != null) socket.close();
                clients.remove(this);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) {
        GameServer server = new GameServer(8888);
        server.start();
    }
}
