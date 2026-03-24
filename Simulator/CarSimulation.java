import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import javax.swing.*;

public class CarSimulation extends JPanel implements KeyListener, MouseListener, MouseMotionListener {
    private Image backgroundImage;
    private static final int BASE_BACKGROUND_SIZE = 144;
    private static final int BASE_CAR_SIZE = 18;
    private Car[] cars;
    private int currentCarIndex;
    private Car draggedCar = null;
    private int mouseX;
    private int mouseY;
    
    private GameClient client;
    private GameServer server;
    private boolean isServer = false;
    private int playerId = 0;
    private boolean networkMode = false;

    public CarSimulation(boolean networkMode, boolean isServer, String serverAddress) {
        this.networkMode = networkMode;
        this.isServer = isServer;
        
        setPreferredSize(new Dimension(800, 800));
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(this);
        addMouseMotionListener(this);

        // 加载背景图片
        try {
            String desktopPath = System.getProperty("user.home") + "\\Desktop";
            backgroundImage = Toolkit.getDefaultToolkit().getImage(desktopPath + "\\background.png");
            if (backgroundImage.getWidth(this) == -1) {
                backgroundImage = Toolkit.getDefaultToolkit().getImage(desktopPath + "\\background.jpg");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        cars = new Car[4];
        cars[0] = new Car(20, 20, new Color(100, 149, 237), BASE_CAR_SIZE, 1);
        cars[1] = new Car(50, 20, new Color(100, 149, 237), BASE_CAR_SIZE, 2);
        cars[2] = new Car(20, 50, Color.RED, BASE_CAR_SIZE, 3);
        cars[3] = new Car(50, 50, Color.RED, BASE_CAR_SIZE, 4);
        currentCarIndex = 0;

        if (networkMode) {
            if (isServer) {
                startServer();
            }
            connectToServer(serverAddress);
            startNetworkUpdateThread();
        }
    }

    private void startServer() {
        server = new GameServer(8888);
        new Thread(() -> {
            server.start();
        }).start();
    }

    private void connectToServer(String serverAddress) {
        client = new GameClient(serverAddress, 8888);
        if (client.connect()) {
            client.setPlayerId(currentCarIndex);
            playerId = currentCarIndex;
        }
    }

    private void startNetworkUpdateThread() {
        new Thread(() -> {
            while (client != null && client.isConnected()) {
                CarState[] states = client.receiveCarStates();
                if (states != null) {
                    SwingUtilities.invokeLater(() -> {
                        for (CarState state : states) {
                            int index = state.getCarId() - 1;
                            if (index >= 0 && index < cars.length) {
                                cars[index].setPosition(state.getX(), state.getY());
                                while (cars[index].getRotation() != state.getRotation()) {
                                    if (cars[index].getRotation() < state.getRotation()) {
                                        cars[index].rotateRight();
                                    } else {
                                        cars[index].rotateLeft();
                                    }
                                }
                            }
                        }
                        repaint();
                    });
                }
                try {
                    Thread.sleep(16);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private void sendCarStateToServer() {
        if (client != null && client.isConnected()) {
            Car currentCar = cars[currentCarIndex];
            CarState state = new CarState(
                currentCar.getNumber(),
                currentCar.getX(),
                currentCar.getY(),
                currentCar.getRotation()
            );
            client.sendCarState(state);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int width = getWidth();
        int height = getHeight();
        int size = Math.min(width, height);
        double scale = (double) size / BASE_BACKGROUND_SIZE;
        
        if (backgroundImage != null) {
            g.drawImage(backgroundImage, 0, 0, size, size, this);
        }
        
        for (Car car : cars) {
            int scaledX = (int) (car.getX() * scale);
            int scaledY = (int) (car.getY() * scale);
            int scaledSize = (int) (car.getSize() * scale);
            
            Graphics2D g2d = (Graphics2D) g;
            AffineTransform oldTransform = g2d.getTransform();
            
            int centerX = scaledX + scaledSize / 2;
            int centerY = scaledY + scaledSize / 2;
            
            g2d.rotate(Math.toRadians(car.getRotation()), centerX, centerY);
            
            g2d.setColor(car.getColor());
            g2d.fillRect(scaledX, scaledY, scaledSize, scaledSize);
            g2d.setColor(Color.WHITE);
            
            int fontSize = (int) (20 * scale);
            g2d.setFont(new Font("Arial", Font.BOLD, fontSize));
            String number = String.valueOf(car.getNumber());
            FontMetrics metrics = g2d.getFontMetrics();
            int x = scaledX + (scaledSize - metrics.stringWidth(number)) / 2;
            int y = scaledY + (scaledSize + metrics.getAscent()) / 2;
            g2d.drawString(number, x, y);
            
            g2d.setTransform(oldTransform);
        }
        
        if (networkMode) {
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.PLAIN, 16));
            String modeText = isServer ? "模式: 服务器" : "模式: 客户端";
            g.drawString(modeText + " | 当前控制: 车" + (currentCarIndex + 1), 10, 20);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int keyCode = e.getKeyCode();

        if (keyCode >= KeyEvent.VK_1 && keyCode <= KeyEvent.VK_4) {
            currentCarIndex = keyCode - KeyEvent.VK_1;
            if (client != null && client.isConnected()) {
                client.setPlayerId(currentCarIndex);
                client.sendControlRequest(currentCarIndex + 1);
            }
            return;
        }

        Car currentCar = cars[currentCarIndex];
        int oldX = currentCar.getX();
        int oldY = currentCar.getY();

        switch (keyCode) {
            case KeyEvent.VK_W:
                currentCar.moveUp();
                break;
            case KeyEvent.VK_S:
                currentCar.moveDown();
                break;
            case KeyEvent.VK_A:
                currentCar.moveLeft();
                break;
            case KeyEvent.VK_D:
                currentCar.moveRight();
                break;
            case KeyEvent.VK_LEFT:
                currentCar.rotateLeft();
                break;
            case KeyEvent.VK_RIGHT:
                currentCar.rotateRight();
                break;
        }

        if (isOutOfBounds(currentCar) || isCollidingWithOtherCars(currentCar)) {
            currentCar.setPosition(oldX, oldY);
        } else {
            if (networkMode) {
                sendCarStateToServer();
            }
        }

        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) {
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    @Override
    public void mousePressed(MouseEvent e) {
        int width = getWidth();
        int height = getHeight();
        int size = Math.min(width, height);
        double scale = (double) size / BASE_BACKGROUND_SIZE;
        
        int mouseX = e.getX();
        int mouseY = e.getY();
        
        int baseX = (int) (mouseX / scale);
        int baseY = (int) (mouseY / scale);
        
        for (Car car : cars) {
            if (baseX >= car.getX() && baseX <= car.getX() + car.getSize() &&
                baseY >= car.getY() && baseY <= car.getY() + car.getSize()) {
                draggedCar = car;
                this.mouseX = baseX;
                this.mouseY = baseY;
                break;
            }
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        draggedCar = null;
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        if (draggedCar != null) {
            int width = getWidth();
            int height = getHeight();
            int size = Math.min(width, height);
            double scale = (double) size / BASE_BACKGROUND_SIZE;
            
            int newMouseX = e.getX();
            int newMouseY = e.getY();
            
            int baseX = (int) (newMouseX / scale);
            int baseY = (int) (newMouseY / scale);
            
            int deltaX = baseX - mouseX;
            int deltaY = baseY - mouseY;
            
            int oldX = draggedCar.getX();
            int oldY = draggedCar.getY();
            
            draggedCar.setPosition(oldX + deltaX, oldY + deltaY);
            
            if (isOutOfBounds(draggedCar) || isCollidingWithOtherCars(draggedCar)) {
                draggedCar.setPosition(oldX, oldY);
            } else {
                mouseX = baseX;
                mouseY = baseY;
                if (networkMode) {
                    sendCarStateToServer();
                }
            }
            
            repaint();
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
    }

    @Override
    public void mouseEntered(MouseEvent e) {
    }

    @Override
    public void mouseExited(MouseEvent e) {
    }

    @Override
    public void mouseMoved(MouseEvent e) {
    }

    private boolean isOutOfBounds(Car car) {
        return car.getX() < 0 || car.getX() + car.getSize() > BASE_BACKGROUND_SIZE ||
               car.getY() < 0 || car.getY() + car.getSize() > BASE_BACKGROUND_SIZE;
    }

    private boolean isCollidingWithOtherCars(Car currentCar) {
        for (Car car : cars) {
            if (car != currentCar && currentCar.isColliding(car)) {
                return true;
            }
        }
        return false;
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Car Simulation");
        
        JPanel panel = new JPanel(new GridLayout(3, 1, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel label = new JLabel("请选择启动模式:", JLabel.CENTER);
        label.setFont(new Font("Arial", Font.BOLD, 16));
        
        JButton singlePlayerBtn = new JButton("单人模式");
        JButton serverBtn = new JButton("服务器模式");
        JButton clientBtn = new JButton("客户端模式");
        
        singlePlayerBtn.addActionListener(e -> {
            frame.dispose();
            startSinglePlayer();
        });
        
        serverBtn.addActionListener(e -> {
            frame.dispose();
            startServerMode();
        });
        
        clientBtn.addActionListener(e -> {
            frame.dispose();
            String serverAddress = JOptionPane.showInputDialog(null, 
                "请输入服务器IP地址:", "localhost");
            if (serverAddress != null && !serverAddress.isEmpty()) {
                startClientMode(serverAddress);
            }
        });
        
        panel.add(label);
        JPanel buttonPanel = new JPanel(new GridLayout(1, 3, 10, 10));
        buttonPanel.add(singlePlayerBtn);
        buttonPanel.add(serverBtn);
        buttonPanel.add(clientBtn);
        panel.add(buttonPanel);
        
        frame.add(panel);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
    
    private static void startSinglePlayer() {
        JFrame frame = new JFrame("Car Simulation - 单人模式");
        CarSimulation simulation = new CarSimulation(false, false, "");
        frame.add(simulation);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
    
    private static void startServerMode() {
        JFrame frame = new JFrame("Car Simulation - 服务器模式");
        CarSimulation simulation = new CarSimulation(true, true, "");
        frame.add(simulation);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
    
    private static void startClientMode(String serverAddress) {
        JFrame frame = new JFrame("Car Simulation - 客户端模式");
        CarSimulation simulation = new CarSimulation(true, false, serverAddress);
        frame.add(simulation);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
