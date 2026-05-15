package com.attendance.ui;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ParticleView extends Pane {

    // --- CONFIGURATION ---
    private static final int PARTICLE_COUNT = 60;   // Number of dots
    private static final double CONNECT_DIST = 150; // Distance to draw a line
    private static final double MIN_RADIUS = 3.0;   // Minimum dot size
    private static final double MAX_RADIUS = 6.0;   // Maximum dot size
    private static final double SPEED = 0.5;        // LOWER = SLOWER (was 1.5)

    private final List<Particle> particles = new ArrayList<>();
    private final Canvas canvas; // We draw lines on this
    private final Random random = new Random();

    public ParticleView(double width, double height) {
        setPrefSize(width, height);
        this.setPickOnBounds(false); // Let clicks pass through
        this.setMouseTransparent(true);

        // 1. Create a Canvas for the lines (Performance optimization)
        canvas = new Canvas(width, height);
        // Bind canvas size to the pane size so lines update when window resizes
        canvas.widthProperty().bind(this.widthProperty());
        canvas.heightProperty().bind(this.heightProperty());
        getChildren().add(canvas); // Add Canvas FIRST (behind dots)

        // 2. Initialize Particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            addParticle();
        }

        // 3. Start Animation Loop
        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                updateParticles();
                drawLines();
            }
        };
        timer.start();
    }

    private void addParticle() {
        double radius = MIN_RADIUS + (random.nextDouble() * (MAX_RADIUS - MIN_RADIUS));
        
        // Color: Light Blue/Grey
        Color color = Color.rgb(52, 152, 219, 0.6); 
        
        Circle circle = new Circle(radius, color);
        
        // Start somewhere random
        double startX = random.nextDouble() * 1000; 
        double startY = random.nextDouble() * 800;
        
        circle.setTranslateX(startX);
        circle.setTranslateY(startY);

        getChildren().add(circle); // Add dots on top of the canvas
        particles.add(new Particle(circle));
    }

    private void updateParticles() {
        double w = getWidth();
        double h = getHeight();
        if (w == 0 || h == 0) return;

        for (Particle p : particles) {
            // Move
            p.x += p.dx;
            p.y += p.dy;

            // Bounce off walls
            if (p.x < 0 || p.x > w) p.dx *= -1;
            if (p.y < 0 || p.y > h) p.dy *= -1;

            p.node.setTranslateX(p.x);
            p.node.setTranslateY(p.y);
        }
    }

    private void drawLines() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();

        // Clear the old lines
        gc.clearRect(0, 0, w, h);
        gc.setLineWidth(1.0);

        // Compare every particle to every other particle
        for (int i = 0; i < particles.size(); i++) {
            Particle p1 = particles.get(i);
            
            for (int j = i + 1; j < particles.size(); j++) {
                Particle p2 = particles.get(j);

                // Calculate distance
                double dist = Math.hypot(p1.x - p2.x, p1.y - p2.y);

                // If close enough, draw a line
                if (dist < CONNECT_DIST) {
                    // Opacity fades as they get further apart
                    double opacity = 1.0 - (dist / CONNECT_DIST);
                    
                    // Set line color (Grey/Blue) with dynamic opacity
                    gc.setStroke(Color.rgb(100, 100, 100, opacity));
                    gc.strokeLine(p1.x, p1.y, p2.x, p2.y);
                }
            }
        }
    }

    // Inner class for logic
    private static class Particle {
        Circle node;
        double x, y, dx, dy;

        public Particle(Circle node) {
            this.node = node;
            this.x = node.getTranslateX();
            this.y = node.getTranslateY();
            Random r = new Random();
            
            // Random slow velocity
            this.dx = (r.nextDouble() * SPEED * 2) - SPEED;
            this.dy = (r.nextDouble() * SPEED * 2) - SPEED;
        }
    }
}