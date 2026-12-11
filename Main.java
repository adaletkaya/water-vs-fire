import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * Main: Entry point for the Java Swing application.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Water vs Fire: Math Battle");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());
            frame.setResizable(false);

            GamePanel gamePanel = new GamePanel();

            JPanel controlBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8));
            controlBar.setBackground(new Color(15, 23, 42));

            JButton startBtn = createStyledButton("Start / Restart", new Color(2, 136, 209));
            startBtn.addActionListener(e -> gamePanel.startNewGame());

            JButton pauseBtn = createStyledButton("Pause (P)", new Color(71, 85, 105));
            pauseBtn.addActionListener(e -> gamePanel.togglePause());

            JLabel modeLabel = createStyledLabel("Mode:");
            JComboBox<String> modeBox = new JComboBox<>(new String[]{
                    GameConfig.GameMode.VS_AI.label,
                    GameConfig.GameMode.TWO_PLAYER.label
            });
            modeBox.setFocusable(false);
            modeBox.addActionListener(e -> {
                int idx = modeBox.getSelectedIndex();
                gamePanel.setGameMode(idx == 0 ? GameConfig.GameMode.VS_AI : GameConfig.GameMode.TWO_PLAYER);
            });

            JLabel diffLabel = createStyledLabel("Level:");
            JComboBox<String> diffBox = new JComboBox<>(new String[]{
                    GameConfig.Difficulty.EASY.label,
                    GameConfig.Difficulty.MEDIUM.label,
                    GameConfig.Difficulty.HARD.label
            });
            diffBox.setFocusable(false);
            diffBox.addActionListener(e -> {
                int idx = diffBox.getSelectedIndex();
                GameConfig.Difficulty d = (idx == 0) ? GameConfig.Difficulty.EASY
                        : (idx == 1) ? GameConfig.Difficulty.MEDIUM : GameConfig.Difficulty.HARD;
                gamePanel.setDifficulty(d);
            });

            gamePanel.setOnSettingsChanged(() -> {
                modeBox.setSelectedIndex(gamePanel.getGameMode() == GameConfig.GameMode.VS_AI ? 0 : 1);
                int diffIdx = (gamePanel.getDifficulty() == GameConfig.Difficulty.EASY) ? 0
                        : (gamePanel.getDifficulty() == GameConfig.Difficulty.MEDIUM ? 1 : 2);
                diffBox.setSelectedIndex(diffIdx);
            });

            JButton soundBtn = createStyledButton("Sound: On", new Color(46, 125, 50));
            soundBtn.addActionListener(e -> {
                SoundManager.toggleMute();
                soundBtn.setText(SoundManager.isMuted() ? "Sound: Off" : "Sound: On");
                soundBtn.setBackground(SoundManager.isMuted() ? new Color(198, 40, 40) : new Color(46, 125, 50));
                gamePanel.requestFocusInWindow();
            });

            JButton helpBtn = createStyledButton("How to Play?", new Color(230, 81, 0));
            helpBtn.addActionListener(e -> gamePanel.showHowToPlay());

            controlBar.add(startBtn);
            controlBar.add(pauseBtn);
            controlBar.add(modeLabel);
            controlBar.add(modeBox);
            controlBar.add(diffLabel);
            controlBar.add(diffBox);
            controlBar.add(soundBtn);
            controlBar.add(helpBtn);

            frame.add(controlBar, BorderLayout.NORTH);
            frame.add(gamePanel, BorderLayout.CENTER);

            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            gamePanel.requestFocusInWindow();
        });
    }

    private static JButton createStyledButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFocusable(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        return btn;
    }

    private static JLabel createStyledLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(Color.WHITE);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        return lbl;
    }
}