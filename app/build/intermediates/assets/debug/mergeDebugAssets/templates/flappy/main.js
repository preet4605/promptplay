var birdVelocityY = 0;
var gravity = 900;
var jumpStrength = -400;
var isGameOver = false;
var pipeTimer = 0;

function update(dt) {
    if (isGameOver) return;
    
    // Apply gravity
    birdVelocityY += gravity * dt;
    move("bird", 0, birdVelocityY * dt);
    
    // Tap to flap
    if (isTouchPressed()) {
        birdVelocityY = jumpStrength;
    }
    
    // Spawn pipes (simplified logic)
    pipeTimer += dt;
    if (pipeTimer > 2.0) {
        pipeTimer = 0;
        // spawn("pipe", 400, Math.random() * 200);
    }
}

onCollision(function(a, b) {
    if (a === "bird" || b === "bird") {
        isGameOver = true;
        logError("Game Over!");
        spawnParticles(0, 0, "#FF0000", 20);
    }
});
