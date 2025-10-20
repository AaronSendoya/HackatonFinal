package com.example.motionremote.sensors;

public class ShakeDetector {
    public interface OnShakeListener { void onShake(); }

    private final OnShakeListener listener;
    private final float gThreshold;
    private final long windowMs;
    private final long minIntervalMs;

    private float gravityX = 0f;
    private float gravityY = 0f;
    private float gravityZ = 0f;

    private boolean windowActive = false;
    private long windowStartMs = 0L;
    private long lastShakeMs = 0L;

    public ShakeDetector(OnShakeListener listener, float gThreshold, long windowMs, long minIntervalMs) {
        this.listener = listener;
        this.gThreshold = gThreshold;
        this.windowMs = windowMs;
        this.minIntervalMs = minIntervalMs;
    }

    public void onAccelerometer(float ax, float ay, float az, long timestampNanos) {
        long nowMs = timestampNanos / 1_000_000L;

        // High-pass filter simple para remover gravedad
        final float alpha = 0.8f;
        gravityX = alpha * gravityX + (1 - alpha) * ax;
        gravityY = alpha * gravityY + (1 - alpha) * ay;
        gravityZ = alpha * gravityZ + (1 - alpha) * az;

        float gx = ax - gravityX;
        float gy = ay - gravityY;
        float gz = az - gravityZ;

        float gMag = (float) Math.sqrt(gx * gx + gy * gy + gz * gz) / 9.80665f; // magnitud en "g"

        if (gMag > gThreshold) {
            if (!windowActive) {
                windowActive = true;
                windowStartMs = nowMs;
            }
        }

        if (windowActive) {
            if (nowMs - windowStartMs >= windowMs) {
                // Fin de ventana; registrar sacudida si pasó el mínimo intervalo
                windowActive = false;
                if (nowMs - lastShakeMs >= minIntervalMs) {
                    lastShakeMs = nowMs;
                    if (listener != null) listener.onShake();
                }
            }
        }
    }
}


