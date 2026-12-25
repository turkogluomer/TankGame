import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.input.KeyEvent;
import javafx.scene.image.ImageView;
import javafx.scene.image.Image;
import javafx.util.Duration;
import javafx.scene.text.Text;
import java.util.*;

public class Main extends Application {
    private GameManager gameManager;

    /**
     * The entry point for the JavaFX application.
     * Sets up the primary stage and scene, and initializes the GameManager
     */
    public void start(Stage primaryStage) {
        Pane root = new Pane(); //Root pane where all game elements will be added
        Scene scene = new Scene(root, 800, 602);
        scene.setFill(Color.BLACK);
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);//Prevent the window from being resized to keep the walls against the edge
        primaryStage.setTitle("Tank 2025");
        gameManager = new GameManager(root);//Initialize the GameManager
        scene.setOnKeyPressed(e -> gameManager.handleInput(e));//Set up key press event handler
        primaryStage.show();
    }

    // Abstract base class for all tanks in the game
    abstract class Tank{
        protected double x, y;// Position of the tank
        protected ImageView imageView;//Visual representation of tank
        protected int direction = 1;//Default direction of the tank (0: Up, 1: Right, 2: Down, 3: Left)

        public abstract void move();//Abstract method for tank movement
        public abstract void fire();//Abstract method for tank firing
    }

    //Represents the player's tank
    class PlayerTank extends Tank {
        private int lives = 3;//Number of lives the player has
        private int score = 0;//Player's score
        //Images for animation
        private Image image = new Image("assets/yellowTank1.png");
        private Image image1 = new Image("assets/yellowTank2.png");
        private boolean changeImage = false;//Variable to control visual change
        //Tank sizes
        private double tankWidth = image.getWidth();
        private double tankHeight = image.getHeight();
        private boolean canFire = true;//Cooldown variable to fire

        /**
         * Constructor for PlayerTank
         * x initial x coordinate
         * y initial y coordinate
         */
        PlayerTank(double x, double y) {
            this.x = x;
            this.y = y;
            imageView = new ImageView(image);//Create ImageView with the initial image
            //İnsert Image at start position
            imageView.setLayoutX(x);
            imageView.setLayoutY(y);
        }

        /**
         *Moves the player tank based on its current direction
         *Also handles wall collisions and animates the tank image
         */
        @Override
        public void move() {
            //If the tank is not on the root pane (after being destroyed),do nothing until respawn
            if (!gameManager.root.getChildren().contains(imageView)) {
                return;
            }
            double presentX = x;//Store current x for collision check
            double presentY = y;//Store current y for collision check

            //Determine movement based on direction and rotate the image accordingly
            switch (direction) {
                case 0:
                    imageView.setRotate(270);
                    presentY = presentY - 5;
                    break;
                case 1:
                    imageView.setRotate(0);
                    presentX = presentX + 5;
                    break;
                case 2:
                    imageView.setRotate(90);
                    presentY = presentY + 5;
                    break;
                case 3:
                    imageView.setRotate(180);
                    presentX = presentX - 5;
                    break;
            }

            //Check for collision with walls before updating position
            if(!gameManager.collidesWithWall(presentX,presentY,tankWidth,tankHeight)){
                x = presentX;//Update x
                y = presentY;//Update y
                imageView.setLayoutX(x);//Apply new x to ImageView
                imageView.setLayoutY(y);//Apply new x to ImageView
            }

            //Toggle tank image for animation
            changeImage = !changeImage;
            imageView.setImage(changeImage ? image1 : image);
        }

        /**
         *Allows player tank to fire a bullet
         *Implements firing cooldown to prevent rapid firing
         */
        @Override
        public void fire() {
            //If tank is not on root pane,do nothing
            if (!gameManager.root.getChildren().contains(imageView)) {
                return;
            }
            if (canFire) {
                gameManager.spawnBullet(this);//Spawn a new bullet
                canFire = false;//Set firing cooldown

                //Create a timeline for the firing cooldown
                Timeline cooldown = new Timeline(new KeyFrame(Duration.seconds(0.5), event -> {
                    canFire = true;
                }));
                cooldown.setCycleCount(1);//Run once
                cooldown.play();
            }
        }

        /**
         *Decreases the player's lives.If lives reach zero ends the game,otherwise respawns the tank
         */
        void loseLife() {
            lives--;
            if (lives == 0) {
                gameManager.showGameOver();
            } else {
                respawn();
            }
        }

        /**
         * Respawns the player tank at a predefined starting position.
         */
        void respawn() {
            this.x = 170;//Set respawn x
            this.y = 500;//Set respawn y
            //Apply new coordinates to ImageView
            imageView.setLayoutX(x);
            imageView.setLayoutY(y);
            imageView.setRotate(0);//Reset tank rotation
        }
    }

    //Represents an enemy tank
    class EnemyTank extends Tank {
        private Timeline timeline;//Timeline for continuous movement
        private Timeline changeDirection;//Timeline for changing direction randomly
        private Timeline fireTimeline;//Timeline for firing bullets randomly
        private boolean changeImage = false;//Variable to control visual change
        //Images for animation
        private Image image = new Image("assets/whiteTank1.png");
        private Image image1 = new Image("assets/whiteTank2.png");

        /**
         *Constructor for EnemyTank
         *Initializes position,sets up movement,direction change,and firing timelines
         *x initial x coordinate
         *y initial y coordinate
         */
        EnemyTank(double x, double y) {
            this.x = x;
            this.y = y;
            imageView = new ImageView("assets/whiteTank1.png");//Create ImageView with initial image
            //Set inital position of image
            imageView.setLayoutX(x);
            imageView.setLayoutY(y);
            direction = new Random().nextInt(4);//Set a random initial direction
            //Timeline for continuous movement
            timeline = new Timeline(new KeyFrame(Duration.seconds(0.15), e -> move()));
            timeline.setCycleCount(Timeline.INDEFINITE);
            timeline.play();
            //Timeline for changing direction randomly,every 1 to 4 seconds
            changeDirection = new Timeline(new KeyFrame(Duration.seconds(1 + Math.random() * 3), e -> {direction = new Random().nextInt(4);}));
            changeDirection.setCycleCount(Timeline.INDEFINITE);
            changeDirection.play();
            //Timeline for firing randomly,every 1 to 3 seconds
            fireTimeline = new Timeline(new KeyFrame(Duration.seconds(1 + Math.random() * 2), e -> fire()));
            fireTimeline.setCycleCount(Timeline.INDEFINITE);
            fireTimeline.play();
            //Add all timelines to game manager2s active timelines list for pausing and stopping
            gameManager.activeTimelines.add(timeline);
            gameManager.activeTimelines.add(changeDirection);
            gameManager.activeTimelines.add(fireTimeline);
        }

        /**
         *Moves enemy tank based on its current direction
         *Handles wall collisions by changing direction. Animates the tank image
         */
        @Override
        public void move() {
            //Store current cordinates
            double currentX = x;
            double currentY = y;

            //Determine movement based on direction and rotate image accordingly
            switch (direction) {
                case 0:
                    currentY -= 5; imageView.setRotate(270);
                    break;
                case 1:
                    currentX += 5; imageView.setRotate(0);
                    break;
                case 2:
                    currentY += 5; imageView.setRotate(90);
                    break;
                case 3:
                    currentX -= 5; imageView.setRotate(180);
                    break;
            }

            //Check for collision with walls
            if (!gameManager.collidesWithWall(currentX, currentY, 32, 32)) {
                //Update coordinates
                x = currentX;
                y = currentY;
                //Apply new coordinates to ImageView
                imageView.setLayoutX(x);
                imageView.setLayoutY(y);
            } else {
                direction = new Random().nextInt(4);//Change direction randomly if collision occurs
            }

            //Toggle tank image for animation
            changeImage = !changeImage;
            imageView.setImage(changeImage ? image1 : image);
        }

        /**
         *Allows enemy tank to fire bullet
         */
        @Override
        public void fire() {
            gameManager.spawnBullet(this);
        }
    }

    //Represents bullet fired by a tank
    class Bullet{
        private double x, y;//Position of the bullet
        private ImageView imageView;//Visual representation of bullet
        private int direction;//Direction of bullet inherits from owner tank
        private Tank owner;//The tank that fired this bullet

        /**
         *Constructor for Bullet
         */
        Bullet(double x, double y, int direction, Tank owner) {
            this.x = x;
            this.y = y;
            this.direction = direction;
            this.owner = owner;
            imageView = new ImageView("assets/bullet.png");
            //Applying coordinates to ImageView
            imageView.setLayoutX(x);
            imageView.setLayoutY(y);
        }
    }

    //Represents wall obstacle in game
    class Wall{
        private double x, y;//Position of wall
        private ImageView imageView;//Visual representation of wall

        /**
         * Constructor for Wall.
         */
        Wall(double x, double y) {
            this.x = x;
            this.y = y;
            imageView = new ImageView(new Image("assets/wall.png"));
            //Applying coordinates to ImageView
            imageView.setLayoutX(x);
            imageView.setLayoutY(y);
        }
    }

    //Represents explosion
    class Explosion{
        private double x, y;//Position of explosion
        private ImageView imageView;//Visual representation of explosion

        /**
         * Constructor for Explosion.
         * image: image to use for the explosion , small or large explosion
         */
        Explosion(double x, double y,ImageView image) {
            this.x = x;
            this.y = y;
            this.imageView = image;
            //Applying coordinates to ImageView
            imageView.setLayoutX(x);
            imageView.setLayoutY(y);
        }
    }

    //Manages the overall game state,entities,and interactions
    class GameManager {
        private Pane root; //Root pane of the game
        private PlayerTank player; //Player's tank
        private List<EnemyTank> enemies = new ArrayList<>(); //List of active enemy tanks
        private List<Bullet> bullets = new ArrayList<>(); //List of active bullets
        private List<Wall> walls = new ArrayList<>(); //List of all walls
        private Random rand = new Random(); //Random number generator
        private Text scoreText; //Text display for the player's score
        private Text liveText; //Text display for the player's lives
        private Text gameOverText; //Text display for game over message
        private boolean gameOver = false; //Check variable if the game is over
        private Text pauseText; //Text display for pause menu
        private boolean paused = false; //Check variable if the game is paused
        private List<Timeline> activeTimelines = new ArrayList<>(); //List of all active timelines to control pausing and stopping

        /**
         * Constructor for GameManager.
         * It starts game
         */
        GameManager(Pane root) {
            this.root = root;
            startGame();
        }

        /**
         *Initializes or restarts the game
         *Resets game state,clears entities,adds walls,and starts game loops
         */
        void startGame() {
            gameOver = false;//Reset gameover check variable
            activeTimelines.clear();//Clear all active timelines to ensure clean restart
            //Clear existing walls,enemies,bullets
            walls.clear();
            enemies.clear();
            bullets.clear();
            root.getChildren().clear();//Clear all nodes from root pane

            addWalls();//Add walls
            player = new PlayerTank(170, 500);//Create player
            //İnitializes player lives and score
            player.lives = 3;
            player.score = 0;
            root.getChildren().add(player.imageView);//Add player to pane

            scoreText = new Text("Score: 0");//Initialize score display
            scoreText.setFill(Color.WHITE);
            scoreText.setX(15);
            scoreText.setY(25);

            liveText = new Text("Lives: "+player.lives);//Initialize lives display
            liveText.setFill(Color.WHITE);
            liveText.setX(15);
            liveText.setY(37);
            root.getChildren().add(liveText);
            root.getChildren().add(scoreText);

            //Timeline for continuous bullet movement
            Timeline bulletTimeline = new Timeline(new KeyFrame(Duration.millis(8), event -> bulletMovement()));
            bulletTimeline.setCycleCount(Timeline.INDEFINITE);
            bulletTimeline.play();
            activeTimelines.add(bulletTimeline);

            //Timeline for spawning enemies
            Timeline enemySpawner = new Timeline(new KeyFrame(Duration.seconds(2), event -> spawnEnemy()));
            enemySpawner.setCycleCount(Timeline.INDEFINITE);
            enemySpawner.play();
            activeTimelines.add(enemySpawner);
        }

        /**
         * Adds predefined walls to the game scene.
         */
        void addWalls() {
            //Single wall sizes
            int width = 16;
            int height = 14;

            //Top and bottom borders
            for (int x = 0; x < 800; x += width) {
                walls.add(new Wall(x, 0));
                walls.add(new Wall(x, 602 - height));
            }

            //Left and right borders
            for (int y = height; y < 600 - height; y += height) {
                walls.add(new Wall(0, y));
                walls.add(new Wall(800 - width, y));
            }

            //Internal walls
            for (int y = 300; y <= 500; y += height) {
                walls.add(new Wall(100, y));
                walls.add(new Wall(116, y));
            }

            for (int y = 300; y <= 500; y += height) {
                walls.add(new Wall(684, y));
                walls.add(new Wall(700, y));
            }

            for (int x = 300; x <= 500; x += width) {
                walls.add(new Wall(x, 300));
                walls.add(new Wall(x, 120));
            }

            //Add all wall image views to the root pane
            for (Wall w : walls) {
                root.getChildren().add(w.imageView);
            }
        }

        /**
         *Checks if a given object collides with any wall
         *xPosition:x coordinate of object
         *yPosition:y coordinate of object
         *width:width of the object
         *height:height of object
         *return true if a collision occurs, false otherwise
         */
        boolean collidesWithWall(double xPosition, double yPosition, double width, double height) {
            for (Wall wall : walls) {
                double wallX = wall.x;
                double wallY = wall.y;
                double wallWidth = wall.imageView.getImage().getWidth();
                double wallHeight = wall.imageView.getImage().getHeight();

                //Check for overlap on x axis
                boolean controlX = xPosition < wallX + wallWidth && xPosition + width > wallX;
                //Check for overlap on y axis
                boolean controlY = yPosition < wallY + wallHeight && yPosition + height > wallY;

                //If both x and y overlap,there's a collision
                if (controlY && controlX) {
                    return true;
                }
            }
            return false;
        }

        /**
         *Spawns a new bullet based on the firing tank's position and direction
         *tank:tank is firing.
         */
        void spawnBullet(Tank tank) {
            Bullet b = new Bullet(tank.x, tank.y, tank.direction, tank);
            bullets.add(b);
            root.getChildren().add(b.imageView);
        }

        /**
         *Updates the position of all active bullets and handles collisions with walls and tanks
         */
        void bulletMovement() {
            //Use iterator to safely remove bullets during iteration
            Iterator<Bullet> iterator = bullets.iterator();
            while (iterator.hasNext()) {
                Bullet b = iterator.next();

                //Move the bullet based on its direction
                switch (b.direction) {
                    case 0:
                        b.y -= 6; break;
                    case 1:
                        b.x += 6; break;
                    case 2:
                        b.y += 6; break;
                    case 3:
                        b.x -= 6; break;
                }

                //Check for collision with walls
                if (collidesWithWall(b.x, b.y, 13, 10)) {
                    root.getChildren().remove(b.imageView);//Remove bullet image
                    iterator.remove();//Remove bullet from list
                    //Create and display a small explosion
                    ImageView image = new ImageView(new Image("assets/smallExplosion.png"));
                    Explosion explosion = new Explosion(b.x, b.y,image);
                    root.getChildren().add(explosion.imageView);
                    //Remove explosion image after a delay
                    Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(0.5),event -> {root.getChildren().remove(image);}));
                    timeline.setCycleCount(1);
                    timeline.play();
                    activeTimelines.add(timeline);
                    continue;//Move to the next bullet
                }

                EnemyTank explosedEnemy = null;//To store enemy tank if hit
                //Check for enemy tanks hitted with bullet
                for (EnemyTank enemy:enemies) {
                    double tankX = enemy.x;
                    double tankY = enemy.y;
                    double tankWidth = 32;
                    double tankHeight = 32;
                    boolean controlX = b.x < tankX + 32 && b.x + 13 > tankX;
                    boolean controlY = b.y < tankY + 32 && b.y + 32 > tankY;
                    if (controlY && controlX) {
                        explosedEnemy = enemy;
                        break;
                    }
                }

                //Check for collision with enemy tanks if the bullet was fired by the player
                if (explosedEnemy != null && b.owner instanceof PlayerTank) {
                    root.getChildren().remove(b.imageView);//Remove bullet image
                    root.getChildren().remove(explosedEnemy.imageView);//Remove enemy tank image
                    bullets.remove(b);//Remove bullet from list
                    //Stop all timelines associated with the destroyed enemy
                    explosedEnemy.timeline.stop();
                    explosedEnemy.changeDirection.stop();
                    explosedEnemy.fireTimeline.stop();
                    enemies.remove(explosedEnemy);//Remove enemy from list

                    //Create and display a big explosion
                    ImageView image1 = new ImageView(new Image("assets/explosion.png"));
                    Explosion explosion1 = new Explosion(explosedEnemy.x, explosedEnemy.y, image1);
                    root.getChildren().add(explosion1.imageView);
                    //Remove explosion image after delay
                    Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(0.5), event -> {root.getChildren().remove(image1);}));
                    timeline.setCycleCount(1);
                    timeline.play();

                    //Increase player's score and update score display
                    player.score += 1;
                    scoreText.setText("Score: " + player.score);

                    activeTimelines.add(timeline);

                    continue;//Move to the next bullet
                }

                //Check for collision with player tank if the bullet was fired by an enemy
                if (b.owner instanceof EnemyTank) {
                    double tankX = player.x;
                    double tankY = player.y;
                    double tankWidth = 32;
                    double tankHeight = 32;
                    boolean controlX = b.x < tankX + 32 && b.x + 13 > tankX;
                    boolean controlY = b.y < tankY + 32 && b.y + 32 > tankY;
                    if (controlY && controlX) {
                        //Remove bullet image and remove player tank image temporarily
                        root.getChildren().remove(b.imageView);
                        root.getChildren().remove(player.imageView);
                        bullets.remove(b);//Remove bullet from list
                        //Create and display a big explosion for the player tank
                        ImageView image1 = new ImageView(new Image("assets/explosion.png"));
                        Explosion explosion1 = new Explosion(player.x, player.y, image1);
                        root.getChildren().add(explosion1.imageView);
                        //Remove explosion image after delay
                        Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(0.5), event -> {root.getChildren().remove(image1);}));
                        timeline.setCycleCount(1);
                        timeline.play();
                        player.loseLife();//Player loses live
                        liveText.setText("Lives: " + player.lives);//Update lives display
                        //Add a delay before respawning the player
                        Timeline timeline1 = new Timeline(new KeyFrame(Duration.seconds(3), event -> {
                            if(!gameOver){//Only respawn if game is not over
                                player.respawn();
                                if (!root.getChildren().contains(player.imageView)) {
                                    root.getChildren().add(player.imageView);
                                }
                            }
                        }));
                        timeline1.setCycleCount(1);
                        timeline1.play();
                        activeTimelines.add(timeline);
                        activeTimelines.add(timeline1);
                    }
                }

                //Update bullet coordinates
                b.imageView.setLayoutX(b.x);
                b.imageView.setLayoutY(b.y);
            }
        }

        /**
         *Spawns new enemy tank at a random valid position if the current enemy count is below limit
         */
        void spawnEnemy(){
            double spawnY = 80;//Fixed y coordinate for spawning
            double spawnX = rand.nextInt(800-16);//Random x coordinate within bounds
            double tankWidth = 32;
            double tankHeight = 32;

            if (enemies.size() < 7) {//Only spawn if less than 7 enemies are currently active
                if (!collidesWithWall(spawnX, spawnY, tankWidth, tankHeight)) {//Check if the spawn location is clear of walls
                    EnemyTank enemy = new EnemyTank(spawnX, spawnY);
                    enemies.add(enemy);
                    root.getChildren().add(enemy.imageView);
                }
            }
        }

        /**
         *Toggles tgame's pause state
         * Pauses and plays all active timelines and displays and hides the pause text
         */
        void pauseFrame(){
            if(gameOver){//Cannot pause if game is over !!!
                return;
            }
            if (!paused) {//If currently not paused pause the game
                paused = true;

                //Pause all active timelines
                for (Timeline t : activeTimelines) {
                    t.pause();
                }

                //Display pause menü
                pauseText = new Text("Game Paused\nPress R to restart game\nPress Esc to exit the game\nPress P to return to the game");
                pauseText.setFill(Color.RED);
                pauseText.setStyle("-fx-font-size: 20px; -fx-text-alignment: center;");
                pauseText.setX(280);
                pauseText.setY(215);
                root.getChildren().add(pauseText);

            }
            else { //If currently paused unpause the game
                paused = false;

                //Play all active timelines
                for (Timeline t : activeTimelines) {
                    t.play();
                }

                root.getChildren().remove(pauseText);//Remove pause message
            }
        }

        /**
         *Displays the game over screen and stops all game activity
         */
        void showGameOver() {
            gameOver = true;

            //Stop all active timelines
            for (Timeline t : activeTimelines) {
                t.stop();
            }

            //Display game over menü with final score
            gameOverText = new Text("GAME OVER!\nYour Score: " + player.score + "\n\nPress R to restart!\nPress Esc to exit the game!");
            gameOverText.setFill(Color.RED);
            gameOverText.setStyle("-fx-font-size: 24px; -fx-text-alignment: center;");
            gameOverText.setX(250);
            gameOverText.setY(250);
            root.getChildren().add(gameOverText);
        }

        /**
         *Handles keyboard input from the player
         *Controls player tank movement,firing,pausing,and game restart and exit
         */
        void handleInput(KeyEvent e) {
            if (gameOver) {//If game is over, only handle restart or exit
                switch (e.getCode()) {
                    case R:
                        root.getChildren().remove(gameOverText);//Remove game over text
                        startGame();//Start a new game
                        break;
                    case ESCAPE:
                        System.exit(0);//Exit game
                        break;
                }
                return;//Do not process other inputs if game is over
            }

            if (paused) {//If game is paused,handle pause menu options
                switch (e.getCode()) {
                    case R:
                        root.getChildren().remove(pauseText);// Remove pause text
                        paused = false;
                        startGame();// Start a new game
                        break;
                    case ESCAPE:
                        System.exit(0);//Exit game from pause menu
                        break;
                    case P:
                        pauseFrame();//Unpause game
                        break;
                }
                return;//Do not process other inputs if paused
            }

            //Handle normal game inputs for player tank
            switch (e.getCode()) {
                case UP:
                    player.direction = 0;
                    player.move();
                    break;
                case RIGHT:
                    player.direction = 1;
                    player.move();
                    break;
                case DOWN:
                    player.direction = 2;
                    player.move();
                    break;
                case LEFT:
                    player.direction = 3;
                    player.move();
                    break;
                case X:
                    player.fire();
                    break;
                case P:
                    pauseFrame();
                    break;
            }
        }
    }

    /**
     * Main method to launch the JavaFX application.
     */
    public static void main(String[] args) {
        launch(args);
    }
}