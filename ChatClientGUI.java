import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

public class ChatClientGUI extends JFrame {
    private static final int DEFAULT_PORT = 9001;
    private static final String EVERYONE = "Everyone";
    private static final Color SENT_BUBBLE = new Color(219, 234, 254);
    private static final Color RECEIVED_BUBBLE = new Color(241, 245, 249);
    private static final Color PRIVATE_BUBBLE = new Color(254, 243, 199);
    private static final Color SENT_TITLE = new Color(29, 78, 216);
    private static final Color RECEIVED_TITLE = new Color(51, 65, 85);
    private static final Color PRIVATE_TITLE = new Color(146, 64, 14);

    private final JTextField hostField = new JTextField("localhost");
    private final JTextField portField = new JTextField(String.valueOf(DEFAULT_PORT));
    private final JTextField nameField = new JTextField("User");
    private final JTextField messageField = new JTextField();
    private final JTextPane chatArea = new JTextPane();
    private final JButton connectButton = new JButton("Connect");
    private final JButton sendButton = new JButton("Send");
    private final JButton clearButton = new JButton("Clear");
    private final JButton saveButton = new JButton("Save");
    private final JLabel statusLabel = new JLabel("Disconnected");
    private final DefaultListModel<String> usersModel = new DefaultListModel<>();
    private final JList<String> usersList = new JList<>(usersModel);
    private final DefaultComboBoxModel<String> recipientModel = new DefaultComboBoxModel<>(new String[] { EVERYONE });
    private final JComboBox<String> recipientBox = new JComboBox<>(recipientModel);

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String username = "";

    public ChatClientGUI() {
        super("Real Time Chat");
        buildUI();
        bindActions();
    }

    private void buildUI() {
        Color background = new Color(244, 247, 251);
        Color panelColor = Color.WHITE;
        Color borderColor = new Color(214, 221, 232);
        Color primaryColor = new Color(36, 99, 235);

        getContentPane().setBackground(background);
        setLayout(new BorderLayout(12, 12));

        JPanel connectionPanel = new JPanel(new GridBagLayout());
        connectionPanel.setBackground(panelColor);
        connectionPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, borderColor),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 4, 0, 4);
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addLabeledField(connectionPanel, gbc, 0, "Name", nameField, 120);
        addLabeledField(connectionPanel, gbc, 2, "Host", hostField, 180);
        addLabeledField(connectionPanel, gbc, 4, "Port", portField, 80);

        gbc.gridx = 6;
        gbc.weightx = 0;
        connectButton.setBackground(primaryColor);
        connectButton.setForeground(Color.WHITE);
        connectButton.setFocusPainted(false);
        connectionPanel.add(connectButton, gbc);

        chatArea.setEditable(false);
        chatArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        chatArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        chatArea.setBackground(Color.WHITE);

        JScrollPane chatScrollPane = new JScrollPane(chatArea);
        chatScrollPane.setBorder(BorderFactory.createLineBorder(borderColor));

        JPanel usersPanel = new JPanel(new BorderLayout(0, 8));
        usersPanel.setBackground(panelColor);
        usersPanel.setPreferredSize(new Dimension(170, 100));
        usersPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        usersPanel.add(new JLabel("Online Users"), BorderLayout.NORTH);
        usersPanel.add(new JScrollPane(usersList), BorderLayout.CENTER);

        JPanel centerPanel = new JPanel(new BorderLayout(10, 0));
        centerPanel.setBackground(background);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        centerPanel.add(chatScrollPane, BorderLayout.CENTER);
        centerPanel.add(usersPanel, BorderLayout.EAST);

        JPanel messagePanel = new JPanel(new BorderLayout(8, 0));
        messagePanel.setBackground(background);
        messagePanel.setBorder(BorderFactory.createEmptyBorder(0, 14, 14, 14));
        messageField.setPreferredSize(new Dimension(100, 36));
        recipientBox.setPreferredSize(new Dimension(140, 36));
        sendButton.setPreferredSize(new Dimension(90, 36));
        sendButton.setEnabled(false);

        JPanel buttonsPanel = new JPanel(new GridBagLayout());
        buttonsPanel.setBackground(background);
        GridBagConstraints buttonGbc = new GridBagConstraints();
        buttonGbc.insets = new Insets(0, 4, 0, 0);
        buttonGbc.gridy = 0;
        buttonGbc.gridx = 0;
        buttonsPanel.add(clearButton, buttonGbc);
        buttonGbc.gridx = 1;
        buttonsPanel.add(saveButton, buttonGbc);
        buttonGbc.gridx = 2;
        buttonsPanel.add(sendButton, buttonGbc);

        messagePanel.add(recipientBox, BorderLayout.WEST);
        messagePanel.add(messageField, BorderLayout.CENTER);
        messagePanel.add(buttonsPanel, BorderLayout.EAST);

        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBackground(background);
        statusPanel.setBorder(BorderFactory.createEmptyBorder(0, 14, 6, 14));
        statusLabel.setForeground(new Color(93, 105, 123));
        statusPanel.add(statusLabel, BorderLayout.WEST);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(background);
        bottomPanel.add(statusPanel, BorderLayout.NORTH);
        bottomPanel.add(messagePanel, BorderLayout.SOUTH);

        add(connectionPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        setMinimumSize(new Dimension(760, 480));
        setSize(900, 620);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setConnected(false);
    }

    private void addLabeledField(JPanel panel, GridBagConstraints gbc, int startX, String label, JTextField field, int width) {
        gbc.gridx = startX;
        gbc.weightx = 0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = startX + 1;
        gbc.weightx = 1;
        field.setPreferredSize(new Dimension(width, 30));
        panel.add(field, gbc);
    }

    private void bindActions() {
        connectButton.addActionListener(event -> connectOrDisconnect());
        sendButton.addActionListener(event -> sendMessage());
        messageField.addActionListener(event -> sendMessage());
        clearButton.addActionListener(event -> chatArea.setText(""));
        saveButton.addActionListener(event -> saveChat());

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent event) {
                closeConnection();
            }
        });
    }

    private void connectOrDisconnect() {
        if (socket != null && socket.isConnected() && !socket.isClosed()) {
            closeConnection();
            return;
        }

        String host = hostField.getText().trim();
        String username = nameField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            setStatus("Port must be a number.");
            return;
        }

        if (username.isEmpty()) {
            setStatus("Enter your name before connecting.");
            return;
        }

        try {
            socket = new Socket(host, port);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            out.println("NAME " + username);
            this.username = username;
            setConnected(true);
            appendSystemMessage("Connected to " + host + ":" + port);
            startReaderThread();
        } catch (IOException e) {
            setStatus("Could not connect: " + e.getMessage());
        }
    }

    private void startReaderThread() {
        Thread readerThread = new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    handleServerMessage(line);
                }
            } catch (IOException e) {
                appendSystemMessage("Connection closed.");
            } finally {
                SwingUtilities.invokeLater(() -> setConnected(false));
                closeConnection();
            }
        });
        readerThread.setDaemon(true);
        readerThread.start();
    }

    private void handleServerMessage(String line) {
        List<String> parts = splitProtocol(line);
        if (parts.isEmpty()) {
            return;
        }

        String type = parts.get(0);
        if ("NAME".equals(type) && parts.size() >= 2) {
            username = unescape(parts.get(1));
            setStatus("Connected as " + username);
        } else if ("SYSTEM".equals(type) && parts.size() >= 2) {
            appendSystemMessage(unescape(parts.get(1)));
        } else if ("MESSAGE".equals(type) && parts.size() >= 4) {
            String sender = unescape(parts.get(1));
            appendChatMessage(sender, EVERYONE, unescape(parts.get(2)), parts.get(3), sender.equals(username), false);
        } else if ("PRIVATE".equals(type) && parts.size() >= 5) {
            String sender = unescape(parts.get(1));
            String receiver = unescape(parts.get(2));
            boolean fromMe = sender.equals(username);
            appendChatMessage(sender, receiver, unescape(parts.get(3)), parts.get(4), fromMe, true);
        } else if ("USERS".equals(type)) {
            updateUsers(parts.size() >= 2 ? parts.get(1) : "");
        }
    }

    private void updateUsers(String usersText) {
        SwingUtilities.invokeLater(() -> {
            String selected = (String) recipientBox.getSelectedItem();
            usersModel.clear();
            recipientModel.removeAllElements();
            recipientModel.addElement(EVERYONE);

            if (!usersText.isEmpty()) {
                for (String rawUser : splitEscaped(usersText, ',')) {
                    String user = unescape(rawUser);
                    usersModel.addElement(user);
                    recipientModel.addElement(user);
                }
            }

            if (selected != null) {
                recipientBox.setSelectedItem(selected);
            }
        });
    }

    private void sendMessage() {
        String message = messageField.getText().trim();
        if (message.isEmpty() || out == null) {
            return;
        }

        String recipient = (String) recipientBox.getSelectedItem();
        if (recipient != null && !EVERYONE.equals(recipient)) {
            out.println("/w " + recipient + " " + message);
        } else {
            out.println(message);
        }

        messageField.setText("");
        messageField.requestFocusInWindow();
    }

    private void saveChat() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("chat-history.txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try (FileWriter writer = new FileWriter(chooser.getSelectedFile())) {
            writer.write(chatArea.getText());
            setStatus("Chat saved.");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not save chat: " + e.getMessage(), "Save Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void appendSystemMessage(String message) {
        appendStyledMessage("System", message, "", Component.CENTER_ALIGNMENT, new Color(93, 105, 123), new Color(248, 250, 252));
    }

    private void appendChatMessage(String sender, String receiver, String message, String time, boolean fromMe, boolean privateMessage) {
        String shownSender = fromMe ? "You" : sender;
        String shownReceiver = username.equals(receiver) ? "You" : receiver;
        String title = shownSender + " -> " + shownReceiver;
        if (privateMessage) {
            title += "  [Private]";
        }
        appendStyledMessage(
                title,
                message,
                time,
                fromMe ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT,
                privateMessage ? PRIVATE_TITLE : (fromMe ? SENT_TITLE : RECEIVED_TITLE),
                privateMessage ? PRIVATE_BUBBLE : (fromMe ? SENT_BUBBLE : RECEIVED_BUBBLE)
        );
    }

    private void appendStyledMessage(String title, String message, String time, float alignment, Color titleColor, Color bubbleColor) {
        SwingUtilities.invokeLater(() -> {
            StyledDocument document = chatArea.getStyledDocument();
            SimpleAttributeSet titleStyle = new SimpleAttributeSet();
            StyleConstants.setBold(titleStyle, true);
            StyleConstants.setForeground(titleStyle, titleColor);
            StyleConstants.setAlignment(titleStyle, toParagraphAlignment(alignment));
            StyleConstants.setFontSize(titleStyle, 12);
            applyMessageInsets(titleStyle, alignment);

            SimpleAttributeSet messageStyle = new SimpleAttributeSet();
            StyleConstants.setForeground(messageStyle, new Color(15, 23, 42));
            StyleConstants.setBackground(messageStyle, bubbleColor);
            StyleConstants.setAlignment(messageStyle, toParagraphAlignment(alignment));
            StyleConstants.setSpaceAbove(messageStyle, 2);
            StyleConstants.setSpaceBelow(messageStyle, 8);
            StyleConstants.setLineSpacing(messageStyle, 0.12f);
            applyMessageInsets(messageStyle, alignment);

            try {
                int titleStart = document.getLength();
                String heading = time == null || time.isEmpty() ? title : title + "  " + time;
                document.insertString(titleStart, heading + System.lineSeparator(), titleStyle);
                document.setParagraphAttributes(titleStart, heading.length(), titleStyle, false);

                int messageStart = document.getLength();
                document.insertString(messageStart, message + System.lineSeparator() + System.lineSeparator(), messageStyle);
                document.setParagraphAttributes(messageStart, message.length(), messageStyle, false);
            } catch (BadLocationException e) {
                setStatus("Could not show message: " + e.getMessage());
            }
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    private int toParagraphAlignment(float alignment) {
        if (alignment == Component.RIGHT_ALIGNMENT) {
            return StyleConstants.ALIGN_RIGHT;
        }
        if (alignment == Component.CENTER_ALIGNMENT) {
            return StyleConstants.ALIGN_CENTER;
        }
        return StyleConstants.ALIGN_LEFT;
    }

    private void applyMessageInsets(SimpleAttributeSet style, float alignment) {
        if (alignment == Component.RIGHT_ALIGNMENT) {
            StyleConstants.setLeftIndent(style, 160);
            StyleConstants.setRightIndent(style, 16);
        } else if (alignment == Component.LEFT_ALIGNMENT) {
            StyleConstants.setLeftIndent(style, 16);
            StyleConstants.setRightIndent(style, 160);
        } else {
            StyleConstants.setLeftIndent(style, 80);
            StyleConstants.setRightIndent(style, 80);
        }
    }

    private void setStatus(String status) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(status));
    }

    private void setConnected(boolean connected) {
        hostField.setEnabled(!connected);
        portField.setEnabled(!connected);
        nameField.setEnabled(!connected);
        sendButton.setEnabled(connected);
        messageField.setEnabled(connected);
        recipientBox.setEnabled(connected);
        connectButton.setText(connected ? "Disconnect" : "Connect");
        statusLabel.setText(connected ? "Connected" : "Disconnected");

        if (!connected) {
            usersModel.clear();
            recipientModel.removeAllElements();
            recipientModel.addElement(EVERYONE);
            username = "";
        }
    }

    private void closeConnection() {
        try {
            if (out != null) {
                out.println("/quit");
            }
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            setStatus("Error while closing connection: " + e.getMessage());
        } finally {
            socket = null;
            in = null;
            out = null;
        }
    }

    private static List<String> splitProtocol(String line) {
        return splitEscaped(line, '|');
    }

    private static List<String> splitEscaped(String text, char delimiter) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean escaped = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (escaped) {
                current.append('\\').append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == delimiter) {
                parts.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        if (escaped) {
            current.append('\\');
        }
        parts.add(current.toString());
        return parts;
    }

    private static String unescape(String value) {
        StringBuilder result = new StringBuilder();
        boolean escaped = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (escaped) {
                result.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else {
                result.append(c);
            }
        }
        if (escaped) {
            result.append('\\');
        }
        return result.toString();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatClientGUI().setVisible(true));
    }
}
