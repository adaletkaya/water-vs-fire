import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * GamePanel: Main drawing canvas and 60 FPS game loop (JPanel + Timer).
 */
public class GamePanel extends JPanel {

    private enum State {
        MENU, PLAYING, PAUSED, GAME_OVER
    }

    private State gameState = State.MENU;
    private GameConfig.GameMode gameMode = GameConfig.GameMode.VS_AI;
    private GameConfig.Difficulty difficulty = GameConfig.Difficulty.EASY;
    private Runnable onSettingsChanged;

    private final Timer gameTimer;
    private final Random random = new Random();
    private final Set<Integer> pressedKeys = new HashSet<>();
    private BufferedImage bgCache;

    private Pump waterPump;
    private Pump firePump;

    private final List<Mob> mobs = new ArrayList<>();
    private final List<Gate> gates = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();

    private int waterBaseHp;
    private int fireBaseHp;
    private int waterScore;
    private int fireScore;
    private int extinguishedCount;
    private int mathComboCount;
    private String winnerText = "";
    private Color winnerColor = GameConfig.HUD_BG;

    private long lastAiSpawnMs = 0;
    private double aiTargetY = 350;
    private long lastGateRefreshMs = 0;
    private static final long GATE_REFRESH_MS = 14000;

    private final Rectangle btnMode1P = new Rectangle();
    private final Rectangle btnMode2P = new Rectangle();
    private final Rectangle btnEasy = new Rectangle();
    private final Rectangle btnMedium = new Rectangle();
    private final Rectangle btnHard = new Rectangle();
    private final Rectangle btnStart = new Rectangle();

    public GamePanel() {
        setPreferredSize(new Dimension(GameConfig.PANEL_WIDTH, GameConfig.PANEL_HEIGHT));
        setFocusable(true);
        setDoubleBuffered(true);

        buildBackgroundCache();
        initGameObjects();
        setupKeyListener();
        setupMouseListener();

        gameTimer = new Timer(GameConfig.TIMER_DELAY_MS, e -> {
            if (gameState == State.PLAYING) {
                updateGame();
            }
            repaint();
        });
        gameTimer.start();
    }

    private void buildBackgroundCache() {
        bgCache = new BufferedImage(GameConfig.PANEL_WIDTH, GameConfig.PANEL_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = bgCache.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawSplitArena(g2d);
        drawAestheticBases(g2d);
        g2d.dispose();
    }

    public void setOnSettingsChanged(Runnable onSettingsChanged) {
        this.onSettingsChanged = onSettingsChanged;
    }

    public GameConfig.GameMode getGameMode() {
        return gameMode;
    }

    public GameConfig.Difficulty getDifficulty() {
        return difficulty;
    }

    private void initGameObjects() {
        double centerY = (GameConfig.PLAYFIELD_TOP + GameConfig.PLAYFIELD_BOTTOM) / 2.0;
        waterPump = new Pump(Mob.Team.WATER, GameConfig.WATER_PUMP_X, centerY);
        firePump = new Pump(Mob.Team.FIRE, GameConfig.FIRE_PUMP_X, centerY);
        waterPump.resetUlti();
        firePump.resetUlti();

        mobs.clear();
        particles.clear();
        floatingTexts.clear();

        waterBaseHp = GameConfig.MAX_BASE_HP;
        fireBaseHp = GameConfig.MAX_BASE_HP;
        waterScore = 0;
        fireScore = 0;
        extinguishedCount = 0;
        mathComboCount = 0;
        winnerText = "";
        winnerColor = GameConfig.HUD_BG;

        spawnGates();
        lastAiSpawnMs = System.currentTimeMillis();
        lastGateRefreshMs = System.currentTimeMillis();
    }

    private void spawnGates() {
        gates.clear();
        int areaHeight = GameConfig.PLAYFIELD_BOTTOM - GameConfig.PLAYFIELD_TOP;
        int gateCount = 5; // More compact gates along the center line
        int spacing = areaHeight / gateCount;

        double centeredX = GameConfig.MID_X - (Gate.GATE_WIDTH / 2.0);
        for (int i = 0; i < gateCount; i++) {
            double gy = GameConfig.PLAYFIELD_TOP + i * spacing + (spacing - Gate.GATE_HEIGHT) / 2.0;
            gates.add(createRandomGate(centeredX, gy));
        }
    }

    private Gate createRandomGate(double x, double y) {
        int roll = random.nextInt(100);
        GateOperation op;
        int val;

        if (difficulty == GameConfig.Difficulty.EASY) {
            if (roll < 40) {
                op = GateOperation.MULTIPLY;
                val = 2;
            } else if (roll < 80) {
                op = GateOperation.ADD;
                val = 2 + random.nextInt(3) * 2;
            } else {
                op = GateOperation.SUBTRACT;
                val = 3 + random.nextInt(3);
            }
        } else if (difficulty == GameConfig.Difficulty.MEDIUM) {
            if (roll < 35) {
                op = GateOperation.MULTIPLY;
                val = (random.nextInt(3) == 0) ? 3 : 2;
            } else if (roll < 65) {
                op = GateOperation.ADD;
                val = 4 + random.nextInt(3) * 2;
            } else if (roll < 85) {
                op = GateOperation.SUBTRACT;
                val = 6 + random.nextInt(5);
            } else {
                op = GateOperation.DIVIDE;
                val = 2;
            }
        } else {
            if (roll < 32) {
                op = GateOperation.MULTIPLY;
                val = (random.nextInt(2) == 0) ? 2 : 3;
            } else if (roll < 58) {
                op = GateOperation.ADD;
                val = 5 + random.nextInt(6);
            } else if (roll < 82) {
                op = GateOperation.SUBTRACT;
                val = 8 + random.nextInt(5);
            } else {
                op = GateOperation.DIVIDE;
                val = 2;
            }
        }

        double vy = difficulty.gatesMove ? ((random.nextBoolean() ? 1 : -1) * 1.1) : 0;
        return new Gate(x, y, op, val, vy);
    }

    private void setupKeyListener() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                pressedKeys.add(code);

                if (code == KeyEvent.VK_P) {
                    togglePause();
                } else if (code == KeyEvent.VK_R) {
                    startNewGame();
                } else if (code == KeyEvent.VK_ENTER && gameState == State.MENU) {
                    startNewGame();
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                pressedKeys.remove(e.getKeyCode());
            }
        });
    }

    private void setupMouseListener() {
        MouseAdapter mouseAdapter = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (gameState != State.MENU) return;
                Point p = e.getPoint();

                if (btnMode1P.contains(p)) {
                    setGameMode(GameConfig.GameMode.VS_AI);
                    notifySettingsChanged();
                } else if (btnMode2P.contains(p)) {
                    setGameMode(GameConfig.GameMode.TWO_PLAYER);
                    notifySettingsChanged();
                } else if (btnEasy.contains(p)) {
                    setDifficulty(GameConfig.Difficulty.EASY);
                    notifySettingsChanged();
                } else if (btnMedium.contains(p)) {
                    setDifficulty(GameConfig.Difficulty.MEDIUM);
                    notifySettingsChanged();
                } else if (btnHard.contains(p)) {
                    setDifficulty(GameConfig.Difficulty.HARD);
                    notifySettingsChanged();
                } else if (btnStart.contains(p)) {
                    startNewGame();
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                if (gameState != State.MENU) {
                    setCursor(Cursor.getDefaultCursor());
                    return;
                }
                Point p = e.getPoint();
                boolean overButton = btnMode1P.contains(p) || btnMode2P.contains(p)
                        || btnEasy.contains(p) || btnMedium.contains(p) || btnHard.contains(p)
                        || btnStart.contains(p);
                setCursor(overButton ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }
        };
        addMouseListener(mouseAdapter);
        addMouseMotionListener(mouseAdapter);
    }

    private void notifySettingsChanged() {
        if (onSettingsChanged != null) {
            onSettingsChanged.run();
        }
        repaint();
    }

    public void startNewGame() {
        initGameObjects();
        gameState = State.PLAYING;
        setCursor(Cursor.getDefaultCursor());
        requestFocusInWindow();
    }

    public void togglePause() {
        if (gameState == State.PLAYING) {
            gameState = State.PAUSED;
        } else if (gameState == State.PAUSED) {
            gameState = State.PLAYING;
        }
        requestFocusInWindow();
    }

    public void setGameMode(GameConfig.GameMode mode) {
        this.gameMode = mode;
        requestFocusInWindow();
    }

    public void setDifficulty(GameConfig.Difficulty difficulty) {
        this.difficulty = difficulty;
        if (gameState == State.PLAYING || gameState == State.MENU) {
            spawnGates();
        }
        requestFocusInWindow();
    }

    public void showHowToPlay() {
        boolean wasPlaying = (gameState == State.PLAYING);
        if (wasPlaying) gameState = State.PAUSED;

        String msg = "WATER vs FIRE: MATH BATTLE\n\n"
                + "• WATER PUMP (Left Side): Move with Up / Down Arrow keys.\n"
                + "  Press SPACE to launch water droplets from the pump's current height.\n"
                + "  Press M when the pump turns full orange to unleash a 20-ball Tsunami Ulti!\n\n"
                + "• FIRE PUMP (Right Side): Move with W / S keys.\n"
                + "  In 2-Player mode, press D to shoot fireballs and A for Tsunami Ulti.\n"
                + "  In 1-Player mode, Fire is controlled by AI.\n\n"
                + "• MATH GATES & SPEED RULE:\n"
                + "  ×2, ×3 : Multiplies passing units!\n"
                + "  +4, +6 : Adds bonus units to the group!\n"
                + "  -10    : Subtracts units that touch it!\n"
                + "  ÷2     : Shrinks units to half size (damage drops from 4 to 2 HP)!\n"
                + "  Note: Units crossing into opponent territory slow down to half speed.\n\n"
                + "• GOAL: Reach the opponent's base to drop their HP to 0! (P: Pause, R: Restart)";

        JOptionPane.showMessageDialog(this, msg, "How to Play?", JOptionPane.INFORMATION_MESSAGE);

        if (wasPlaying) gameState = State.PLAYING;
        requestFocusInWindow();
    }

    private void updateGame() {
        long now = System.currentTimeMillis();

        handlePlayerInput(now);
        if (gameMode == GameConfig.GameMode.VS_AI) {
            updateFireAI(now);
        }

        for (Gate gate : gates) {
            gate.update(difficulty.gatesMove);
        }
        if (now - lastGateRefreshMs >= GATE_REFRESH_MS) {
            spawnGates();
            lastGateRefreshMs = now;
            floatingTexts.add(new FloatingText(GameConfig.MID_X - 55, GameConfig.PLAYFIELD_TOP + 28,
                    "New Gates!", new Color(30, 41, 59)));
        }

        List<Mob> newlySpawned = new ArrayList<>();
        for (Mob mob : mobs) {
            if (!mob.isAlive()) continue;
            mob.update();

            checkGateCollisions(mob, newlySpawned, now);
            checkBaseCollisions(mob);
        }
        mobs.addAll(newlySpawned);

        for (int i = 0; i < gates.size(); i++) {
            if (gates.get(i).isExhausted()) {
                Gate old = gates.get(i);
                floatingTexts.add(new FloatingText(old.getX(), old.getY(), "Gate Empty!", GameConfig.GATE_NEGATIVE));
                gates.set(i, createRandomGate(GameConfig.MID_X - (Gate.GATE_WIDTH / 2.0), old.getY()));
            }
        }

        handleMobVsMobCollisions();

        mobs.removeIf(m -> !m.isAlive());
        updateEffects();

        if (waterBaseHp <= 0 || fireBaseHp <= 0) {
            gameState = State.GAME_OVER;
            if (fireBaseHp <= 0 && waterBaseHp <= 0) {
                winnerText = "DRAW!";
                winnerColor = GameConfig.HUD_BG;
            } else if (fireBaseHp <= 0) {
                winnerText = "WATER TEAM WINS!";
                winnerColor = GameConfig.WATER_PRIMARY;
            } else {
                winnerText = "FIRE TEAM WINS!";
                winnerColor = new Color(211, 47, 47);
            }
            SoundManager.playVictory();
        }
    }

    private void handlePlayerInput(long now) {
        if (pressedKeys.contains(KeyEvent.VK_UP)) {
            waterPump.moveUp();
        }
        if (pressedKeys.contains(KeyEvent.VK_DOWN)) {
            waterPump.moveDown();
        }
        if (pressedKeys.contains(KeyEvent.VK_SPACE) && waterPump.canSpawn(now)) {
            spawnMobFromPump(Mob.Team.WATER, waterPump, now);
            SoundManager.playWaterSpawn();
        }
        if (pressedKeys.contains(KeyEvent.VK_M) && waterPump.isUltiReady()) {
            fireTsunamiUlti(Mob.Team.WATER, waterPump);
        }

        if (pressedKeys.contains(KeyEvent.VK_W)) {
            firePump.moveUp();
        }
        if (pressedKeys.contains(KeyEvent.VK_S)) {
            firePump.moveDown();
        }
        if (gameMode == GameConfig.GameMode.TWO_PLAYER) {
            if (pressedKeys.contains(KeyEvent.VK_D) && firePump.canSpawn(now)) {
                spawnMobFromPump(Mob.Team.FIRE, firePump, now);
                SoundManager.playFireSpawn();
            }
            if (pressedKeys.contains(KeyEvent.VK_A) && firePump.isUltiReady()) {
                fireTsunamiUlti(Mob.Team.FIRE, firePump);
            }
        }
    }

    private void updateFireAI(long now) {
        if (firePump.isUltiReady()) {
            fireTsunamiUlti(Mob.Team.FIRE, firePump);
        }

        if (now - lastAiSpawnMs >= difficulty.aiSpawnIntervalMs) {
            List<Gate> positiveGates = new ArrayList<>();
            for (Gate g : gates) {
                if (g.isPositive()) positiveGates.add(g);
            }
            if (!positiveGates.isEmpty()) {
                Gate target = positiveGates.get(random.nextInt(positiveGates.size()));
                aiTargetY = target.getY() + target.getHeight() / 2.0;
            } else {
                aiTargetY = GameConfig.PLAYFIELD_TOP + 60
                        + random.nextInt(GameConfig.PLAYFIELD_BOTTOM - GameConfig.PLAYFIELD_TOP - 120);
            }

            if (firePump.canSpawn(now)) {
                spawnMobFromPump(Mob.Team.FIRE, firePump, now);
                lastAiSpawnMs = now;
            }
        }

        if (!pressedKeys.contains(KeyEvent.VK_W) && !pressedKeys.contains(KeyEvent.VK_S)) {
            if (firePump.getY() < aiTargetY - 6) {
                firePump.moveDown();
            } else if (firePump.getY() > aiTargetY + 6) {
                firePump.moveUp();
            }
        }
    }

    private void fireTsunamiUlti(Mob.Team team, Pump pump) {
        pump.consumeUlti();

        int count = GameConfig.ULTI_TSUNAMI_COUNT;
        double dir = (team == Mob.Team.WATER) ? 1.0 : -1.0;
        double baseSpeed = GameConfig.MOB_SPEED * 1.28;
        double centerY = pump.getY();
        double spreadHeight = 190.0;

        double minY = GameConfig.PLAYFIELD_TOP + GameConfig.MOB_RADIUS + 4;
        double maxY = GameConfig.PLAYFIELD_BOTTOM - GameConfig.MOB_RADIUS - 4;

        for (int i = 0; i < count; i++) {
            double t = (count > 1) ? ((double) i / (count - 1)) : 0.5;
            double waveArc = Math.sin(t * Math.PI) * 26.0;
            double spawnX = pump.getSpawnX() + dir * waveArc;
            double spawnY = centerY + (t - 0.5) * spreadHeight;
            spawnY = Math.max(minY, Math.min(maxY, spawnY));

            double vy = (t - 0.5) * 0.55;
            mobs.add(new Mob(team, spawnX, spawnY, dir * baseSpeed, vy));
        }

        Color burstColor = (team == Mob.Team.WATER) ? GameConfig.WATER_HIGHLIGHT : GameConfig.FIRE_HIGHLIGHT;
        spawnBurst(pump.getSpawnX(), pump.getY(), burstColor, 18);
        SoundManager.playTsunami();
    }

    private void spawnMobFromPump(Mob.Team team, Pump pump, long now) {
        if (countMobs(team) >= GameConfig.MAX_MOBS_PER_TEAM) return;
        pump.markSpawned(now);

        double vx = (team == Mob.Team.WATER) ? GameConfig.MOB_SPEED : -GameConfig.MOB_SPEED;
        double vy = (random.nextDouble() - 0.5) * 0.4;
        mobs.add(new Mob(team, pump.getSpawnX(), pump.getY(), vx, vy));
    }

    private void checkGateCollisions(Mob mob, List<Mob> newlySpawned, long now) {
        for (Gate gate : gates) {
            if (mob.hasPassedGate(gate.getId())) continue;
            if (!gate.intersects(mob)) continue;

            mob.markGatePassed(gate.getId());
            GateOperation op = gate.getOperation();
            int val = gate.getValue();

            if (op == GateOperation.MULTIPLY) {
                int currentTeamCount = countMobs(mob.getTeam()) + newlySpawned.size();
                int copiesToCreate = Math.min(val - 1, Math.max(0, GameConfig.MAX_MOBS_PER_TEAM - currentTeamCount));
                for (int i = 0; i < copiesToCreate; i++) {
                    double offsetY = (i - copiesToCreate / 2.0) * 14 + (random.nextDouble() - 0.5) * 6;
                    double offsetVy = (random.nextDouble() - 0.5) * 0.8;
                    Mob clone = new Mob(mob.getTeam(), mob.getX(), mob.getY() + offsetY, mob.getVx(), offsetVy);
                    clone.copyPassedGatesFrom(mob);
                    newlySpawned.add(clone);
                }
                if (mob.getTeam() == Mob.Team.WATER) {
                    mathComboCount++;
                    waterScore += 10 * val;
                } else {
                    fireScore += 10 * val;
                }
                floatingTexts.add(new FloatingText(gate.getX(), gate.getY() - 8,
                        op.format(val) + "!", GameConfig.GATE_POSITIVE));
                SoundManager.playGateBonus();

            } else if (op == GateOperation.ADD) {
                if (gate.canTriggerAdd(mob.getTeam(), now)) {
                    int currentTeamCount = countMobs(mob.getTeam()) + newlySpawned.size();
                    int toAdd = Math.min(val, Math.max(0, GameConfig.MAX_MOBS_PER_TEAM - currentTeamCount));
                    for (int i = 0; i < toAdd; i++) {
                        double offsetX = (mob.getTeam() == Mob.Team.WATER ? -1 : 1) * (i % 3) * 10;
                        double offsetY = ((i / 3.0) - 0.5) * 18;
                        Mob extra = new Mob(mob.getTeam(), mob.getX() + offsetX, mob.getY() + offsetY,
                                mob.getVx(), (random.nextDouble() - 0.5) * 0.7);
                        extra.copyPassedGatesFrom(mob);
                        newlySpawned.add(extra);
                    }
                    if (mob.getTeam() == Mob.Team.WATER) {
                        mathComboCount++;
                        waterScore += 5 * val;
                    } else {
                        fireScore += 5 * val;
                    }
                    floatingTexts.add(new FloatingText(gate.getX(), gate.getY() - 8,
                            "+" + val + "!", GameConfig.GATE_POSITIVE));
                    SoundManager.playGateBonus();
                }

            } else if (op == GateOperation.SUBTRACT) {
                if (gate.consumeSubtract()) {
                    mob.kill();
                    spawnBurst(mob.getX(), mob.getY(), GameConfig.GATE_NEGATIVE, 5);
                    floatingTexts.add(new FloatingText(mob.getX(), mob.getY() - 6,
                            "-1", GameConfig.GATE_NEGATIVE));
                    SoundManager.playGatePenalty();
                }

            } else if (op == GateOperation.DIVIDE) {
                mob.applyDivide(val);
                spawnBurst(mob.getX(), mob.getY(), GameConfig.GATE_DIVIDE, 5);
                floatingTexts.add(new FloatingText(mob.getX(), mob.getY() - 6,
                        "÷" + val, GameConfig.GATE_DIVIDE));
                SoundManager.playGatePenalty();
            }
        }
    }

    private void checkBaseCollisions(Mob mob) {
        if (!mob.isAlive()) return;

        int dmg = mob.getDamage();
        if (mob.getTeam() == Mob.Team.WATER && mob.getX() >= GameConfig.PANEL_WIDTH - GameConfig.BASE_WIDTH) {
            mob.kill();
            fireBaseHp = Math.max(0, fireBaseHp - dmg);
            waterScore += 15;
            spawnBurst(mob.getX(), mob.getY(), GameConfig.WATER_HIGHLIGHT, 8);
            floatingTexts.add(new FloatingText(mob.getX() - 45, mob.getY(), "-" + dmg + " HP", GameConfig.WATER_PRIMARY));
        } else if (mob.getTeam() == Mob.Team.FIRE && mob.getX() <= GameConfig.BASE_WIDTH) {
            mob.kill();
            waterBaseHp = Math.max(0, waterBaseHp - dmg);
            fireScore += 15;
            spawnBurst(mob.getX(), mob.getY(), GameConfig.FIRE_HIGHLIGHT, 8);
            floatingTexts.add(new FloatingText(mob.getX() + 10, mob.getY(), "-" + dmg + " HP", GameConfig.FIRE_PRIMARY));
        }
    }

    private void handleMobVsMobCollisions() {
        for (int i = 0; i < mobs.size(); i++) {
            Mob a = mobs.get(i);
            if (!a.isAlive()) continue;

            for (int j = i + 1; j < mobs.size(); j++) {
                Mob b = mobs.get(j);
                if (!b.isAlive() || a.getTeam() == b.getTeam()) continue;

                if (a.collidesWith(b)) {
                    a.kill();
                    b.kill();
                    extinguishedCount++;
                    waterScore += 5;
                    fireScore += 5;

                    waterPump.addDefenseCharge();
                    firePump.addDefenseCharge();

                    double midX = (a.getX() + b.getX()) / 2.0;
                    double midY = (a.getY() + b.getY()) / 2.0;
                    spawnBurst(midX, midY, Color.WHITE, 6);
                    SoundManager.playSplash();
                    break;
                }
            }
        }
    }

    private void spawnBurst(double x, double y, Color color, int count) {
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double speed = 1.0 + random.nextDouble() * 2.2;
            particles.add(new Particle(x, y, Math.cos(angle) * speed, Math.sin(angle) * speed,
                    4 + random.nextInt(5), color));
        }
    }

    private void updateEffects() {
        Iterator<Particle> pIt = particles.iterator();
        while (pIt.hasNext()) {
            Particle p = pIt.next();
            p.update();
            if (!p.isAlive()) pIt.remove();
        }

        Iterator<FloatingText> fIt = floatingTexts.iterator();
        while (fIt.hasNext()) {
            FloatingText ft = fIt.next();
            ft.update();
            if (!ft.isAlive()) fIt.remove();
        }
    }

    private int countMobs(Mob.Team team) {
        int count = 0;
        for (Mob m : mobs) {
            if (m.isAlive() && m.getTeam() == team) count++;
        }
        return count;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        long now = System.currentTimeMillis();

        g2d.drawImage(bgCache, 0, 0, null);
        drawHud(g2d);

        for (Gate gate : gates) {
            gate.draw(g2d);
        }

        waterPump.draw(g2d, now);
        firePump.draw(g2d, now);

        for (Mob mob : mobs) {
            if (mob.isAlive()) mob.draw(g2d);
        }

        for (Particle p : particles) {
            p.draw(g2d);
        }

        for (FloatingText ft : floatingTexts) {
            ft.draw(g2d);
        }

        if (gameState == State.MENU) {
            drawMenuOverlay(g2d);
        } else if (gameState == State.PAUSED) {
            drawOverlay(g2d, "GAME PAUSED", GameConfig.HUD_BG, GameConfig.WATER_PRIMARY,
                    "Press P to resume",
                    "You can change mode and difficulty from the top bar.");
        } else if (gameState == State.GAME_OVER) {
            drawOverlay(g2d, winnerText, winnerColor, winnerColor,
                    "Extinguished Fires: " + extinguishedCount + "  |  Math Combos: " + mathComboCount,
                    "Press R to play again!");
        }
    }

    private void drawSplitArena(Graphics2D g2d) {
        int h = GameConfig.PANEL_HEIGHT - GameConfig.HUD_HEIGHT;

        GradientPaint waterGrad = new GradientPaint(0, 0, GameConfig.WATER_BG_DARK,
                GameConfig.MID_X, 0, GameConfig.WATER_BG_LIGHT);
        g2d.setPaint(waterGrad);
        g2d.fillRect(0, GameConfig.HUD_HEIGHT, GameConfig.MID_X, h);

        GradientPaint fireGrad = new GradientPaint(GameConfig.MID_X, 0, GameConfig.FIRE_BG_LIGHT,
                GameConfig.PANEL_WIDTH, 0, GameConfig.FIRE_BG_DARK);
        g2d.setPaint(fireGrad);
        g2d.fillRect(GameConfig.MID_X, GameConfig.HUD_HEIGHT, GameConfig.MID_X, h);

        Stroke oldStroke = g2d.getStroke();
        g2d.setColor(new Color(100, 116, 139, 130));
        g2d.setStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[]{12f, 10f}, 0f));
        g2d.drawLine(GameConfig.MID_X, GameConfig.HUD_HEIGHT + 8, GameConfig.MID_X, GameConfig.PANEL_HEIGHT - 8);
        g2d.setStroke(oldStroke);
    }

    private void drawAestheticBases(Graphics2D g2d) {
        int top = GameConfig.PLAYFIELD_TOP;
        int height = GameConfig.PLAYFIELD_BOTTOM - GameConfig.PLAYFIELD_TOP;
        int bw = GameConfig.BASE_WIDTH - 14;

        // --- WATER BASE (Left) ---
        int wx = 8;
        // Soft outer aqua aura
        g2d.setColor(new Color(41, 182, 246, 75));
        g2d.fillRoundRect(wx - 4, top - 4, bw + 8, height + 8, 24, 24);

        RoundRectangle2D waterRect = new RoundRectangle2D.Double(wx, top, bw, height, 20, 20);
        GradientPaint wGrad = new GradientPaint(wx, top, new Color(41, 182, 246),
                wx + bw, top + height, new Color(1, 87, 155));
        g2d.setPaint(wGrad);
        g2d.fill(waterRect);

        // Decorative water bubbles / wave highlights clipped inside Water Base
        Shape oldClip = g2d.getClip();
        g2d.setClip(waterRect);
        g2d.setColor(new Color(255, 255, 255, 45));
        g2d.fillOval(wx + 6, top + 28, 22, 22);
        g2d.fillOval(wx + 24, top + 74, 14, 14);
        g2d.fillOval(wx + 10, top + height - 95, 26, 26);
        g2d.fillOval(wx + 30, top + height - 48, 12, 12);
        // Glossy left highlight strip
        g2d.setColor(new Color(225, 245, 254, 95));
        g2d.fillRoundRect(wx + 5, top + 10, 8, height - 20, 8, 8);
        // Glowing right shield edge
        g2d.setColor(new Color(179, 229, 252, 200));
        g2d.fillRect(wx + bw - 5, top, 5, height);
        g2d.setClip(oldClip);

        g2d.setColor(new Color(1, 67, 119));
        g2d.setStroke(new BasicStroke(2.5f));
        g2d.draw(waterRect);

        drawBaseLabel(g2d, "WATER", "BASE", wx, bw, top, height);

        // --- FIRE BASE (Right) ---
        int fx = GameConfig.PANEL_WIDTH - GameConfig.BASE_WIDTH + 6;
        // Soft outer ember aura
        g2d.setColor(new Color(255, 112, 67, 75));
        g2d.fillRoundRect(fx - 4, top - 4, bw + 8, height + 8, 24, 24);

        RoundRectangle2D fireRect = new RoundRectangle2D.Double(fx, top, bw, height, 20, 20);
        GradientPaint fGrad = new GradientPaint(fx, top, new Color(255, 112, 67),
                fx + bw, top + height, new Color(183, 28, 28));
        g2d.setPaint(fGrad);
        g2d.fill(fireRect);

        // Decorative glowing embers clipped inside Fire Base
        g2d.setClip(fireRect);
        g2d.setColor(new Color(255, 213, 79, 65));
        g2d.fillOval(fx + 18, top + 34, 20, 20);
        g2d.fillOval(fx + 8, top + 85, 12, 12);
        g2d.fillOval(fx + 20, top + height - 90, 24, 24);
        g2d.fillOval(fx + 10, top + height - 45, 14, 14);
        // Glossy right highlight strip
        g2d.setColor(new Color(255, 224, 178, 85));
        g2d.fillRoundRect(fx + bw - 13, top + 10, 8, height - 20, 8, 8);
        // Glowing left ember edge
        g2d.setColor(new Color(255, 204, 128, 210));
        g2d.fillRect(fx, top, 5, height);
        g2d.setClip(oldClip);

        g2d.setColor(new Color(141, 20, 20));
        g2d.setStroke(new BasicStroke(2.5f));
        g2d.draw(fireRect);

        drawBaseLabel(g2d, "FIRE", "BASE", fx, bw, top, height);
    }

    private void drawBaseLabel(Graphics2D g2d, String line1, String line2, int x, int w, int top, int height) {
        g2d.setFont(new Font("SansSerif", Font.BOLD, 14));
        FontMetrics fm = g2d.getFontMetrics();
        int cy = top + height / 2;

        int x1 = x + (w - fm.stringWidth(line1)) / 2;
        int x2 = x + (w - fm.stringWidth(line2)) / 2;

        g2d.setColor(new Color(0, 0, 0, 110));
        g2d.drawString(line1, x1 + 1, cy - 6);
        g2d.drawString(line2, x2 + 1, cy + 15);

        g2d.setColor(Color.WHITE);
        g2d.drawString(line1, x1, cy - 7);
        g2d.drawString(line2, x2, cy + 14);
    }

    private void drawHud(Graphics2D g2d) {
        g2d.setColor(GameConfig.HUD_BG);
        g2d.fillRect(0, 0, GameConfig.PANEL_WIDTH, GameConfig.HUD_HEIGHT);

        drawHpBar(g2d, 20, 16, 260, 28, waterBaseHp, GameConfig.WATER_PRIMARY,
                "WATER HP: " + waterBaseHp + "  (Units: " + countMobs(Mob.Team.WATER) + ")");

        drawHpBar(g2d, GameConfig.PANEL_WIDTH - 280, 16, 260, 28, fireBaseHp, GameConfig.FIRE_PRIMARY,
                "FIRE HP: " + fireBaseHp + "  (Units: " + countMobs(Mob.Team.FIRE) + ")");

        g2d.setColor(Color.WHITE);
        g2d.setFont(GameConfig.FONT_HUD);
        String centerText = "WATER SCORE: " + waterScore + "   |   FIRE SCORE: " + fireScore;
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(centerText, (GameConfig.PANEL_WIDTH - fm.stringWidth(centerText)) / 2, 28);

        g2d.setFont(GameConfig.FONT_SMALL);
        g2d.setColor(new Color(148, 163, 184));
        String subText = difficulty.label + " • " + gameMode.label;
        FontMetrics fmSmall = g2d.getFontMetrics();
        g2d.drawString(subText, (GameConfig.PANEL_WIDTH - fmSmall.stringWidth(subText)) / 2, 50);
    }

    private void drawHpBar(Graphics2D g2d, int x, int y, int w, int h, int hp, Color fill, String text) {
        g2d.setColor(new Color(51, 65, 85));
        g2d.fillRoundRect(x, y, w, h, 10, 10);

        int fillW = (int) (w * (hp / (double) GameConfig.MAX_BASE_HP));
        g2d.setColor(fill);
        g2d.fillRoundRect(x, y, fillW, h, 10, 10);

        g2d.setColor(Color.WHITE);
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.drawRoundRect(x, y, w, h, 10, 10);

        g2d.setFont(GameConfig.FONT_SMALL);
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + 19);
    }

    private void drawMenuOverlay(Graphics2D g2d) {
        g2d.setColor(new Color(15, 23, 42, 185));
        g2d.fillRect(0, GameConfig.HUD_HEIGHT, GameConfig.PANEL_WIDTH,
                GameConfig.PANEL_HEIGHT - GameConfig.HUD_HEIGHT);

        int boxW = 720;
        int boxH = 380;
        int boxX = (GameConfig.PANEL_WIDTH - boxW) / 2;
        int boxY = GameConfig.HUD_HEIGHT + (GameConfig.PANEL_HEIGHT - GameConfig.HUD_HEIGHT - boxH) / 2;

        g2d.setColor(Color.WHITE);
        g2d.fillRoundRect(boxX, boxY, boxW, boxH, 24, 24);
        g2d.setColor(GameConfig.WATER_PRIMARY);
        g2d.setStroke(new BasicStroke(4f));
        g2d.drawRoundRect(boxX, boxY, boxW, boxH, 24, 24);

        g2d.setFont(GameConfig.FONT_TITLE);
        g2d.setColor(GameConfig.HUD_BG);
        String title = "WATER vs FIRE: MATH BATTLE";
        FontMetrics fmTitle = g2d.getFontMetrics();
        g2d.drawString(title, boxX + (boxW - fmTitle.stringWidth(title)) / 2, boxY + 52);

        g2d.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2d.setColor(new Color(51, 65, 85));
        String q1 = "1. How many players?";
        FontMetrics fmQ = g2d.getFontMetrics();
        g2d.drawString(q1, boxX + (boxW - fmQ.stringWidth(q1)) / 2, boxY + 95);

        btnMode1P.setBounds(boxX + 80, boxY + 110, 265, 42);
        btnMode2P.setBounds(boxX + 375, boxY + 110, 265, 42);
        drawChoiceButton(g2d, btnMode1P, "1 Player (vs AI)",
                gameMode == GameConfig.GameMode.VS_AI, GameConfig.WATER_PRIMARY);
        drawChoiceButton(g2d, btnMode2P, "2 Players (Same Keyboard)",
                gameMode == GameConfig.GameMode.TWO_PLAYER, GameConfig.WATER_PRIMARY);

        g2d.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2d.setColor(new Color(51, 65, 85));
        String q2 = "2. Select Difficulty:";
        g2d.drawString(q2, boxX + (boxW - fmQ.stringWidth(q2)) / 2, boxY + 185);

        btnEasy.setBounds(boxX + 60, boxY + 200, 185, 42);
        btnMedium.setBounds(boxX + 267, boxY + 200, 185, 42);
        btnHard.setBounds(boxX + 475, boxY + 200, 185, 42);
        drawChoiceButton(g2d, btnEasy, "Easy",
                difficulty == GameConfig.Difficulty.EASY, new Color(46, 125, 50));
        drawChoiceButton(g2d, btnMedium, "Medium",
                difficulty == GameConfig.Difficulty.MEDIUM, new Color(245, 124, 0));
        drawChoiceButton(g2d, btnHard, "Hard",
                difficulty == GameConfig.Difficulty.HARD, new Color(198, 40, 40));

        btnStart.setBounds(boxX + 220, boxY + 268, 280, 48);
        drawChoiceButton(g2d, btnStart, "START GAME (ENTER)", true, new Color(2, 136, 209));

        g2d.setFont(GameConfig.FONT_SMALL);
        g2d.setColor(new Color(100, 116, 139));
        String hint = "Water: Arrows + SPACE (Ulti: M)  |  Fire: W/S (+ D in 2P, Ulti: A)";
        FontMetrics fmHint = g2d.getFontMetrics();
        g2d.drawString(hint, boxX + (boxW - fmHint.stringWidth(hint)) / 2, boxY + 350);
    }

    private void drawChoiceButton(Graphics2D g2d, Rectangle rect, String text, boolean selected, Color activeColor) {
        if (selected) {
            g2d.setColor(activeColor);
            g2d.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 14, 14);
            g2d.setColor(activeColor.darker());
            g2d.setStroke(new BasicStroke(2.5f));
            g2d.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 14, 14);
            g2d.setColor(Color.WHITE);
        } else {
            g2d.setColor(new Color(241, 245, 249));
            g2d.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 14, 14);
            g2d.setColor(new Color(148, 163, 184));
            g2d.setStroke(new BasicStroke(2f));
            g2d.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 14, 14);
            g2d.setColor(new Color(51, 65, 85));
        }

        g2d.setFont(new Font("SansSerif", Font.BOLD, 14));
        FontMetrics fm = g2d.getFontMetrics();
        int tx = rect.x + (rect.width - fm.stringWidth(text)) / 2;
        int ty = rect.y + (rect.height + fm.getAscent()) / 2 - 3;
        g2d.drawString(text, tx, ty);
    }

    private void drawOverlay(Graphics2D g2d, String title, Color titleColor, Color borderColor,
                             String line1, String line2) {
        g2d.setColor(new Color(15, 23, 42, 185));
        g2d.fillRect(0, GameConfig.HUD_HEIGHT, GameConfig.PANEL_WIDTH,
                GameConfig.PANEL_HEIGHT - GameConfig.HUD_HEIGHT);

        int boxW = 680;
        int boxH = 220;
        int boxX = (GameConfig.PANEL_WIDTH - boxW) / 2;
        int boxY = (GameConfig.PANEL_HEIGHT - boxH) / 2;

        g2d.setColor(Color.WHITE);
        g2d.fillRoundRect(boxX, boxY, boxW, boxH, 24, 24);
        g2d.setColor(borderColor);
        g2d.setStroke(new BasicStroke(4f));
        g2d.drawRoundRect(boxX, boxY, boxW, boxH, 24, 24);

        g2d.setFont(GameConfig.FONT_TITLE);
        g2d.setColor(titleColor);
        FontMetrics fmTitle = g2d.getFontMetrics();
        g2d.drawString(title, boxX + (boxW - fmTitle.stringWidth(title)) / 2, boxY + 68);

        g2d.setFont(GameConfig.FONT_SUBTITLE);
        g2d.setColor(new Color(51, 65, 85));
        FontMetrics fmSub = g2d.getFontMetrics();
        g2d.drawString(line1, boxX + (boxW - fmSub.stringWidth(line1)) / 2, boxY + 125);

        g2d.setFont(GameConfig.FONT_SMALL);
        g2d.setColor(new Color(100, 116, 139));
        FontMetrics fmSmall = g2d.getFontMetrics();
        g2d.drawString(line2, boxX + (boxW - fmSmall.stringWidth(line2)) / 2, boxY + 170);
    }
}