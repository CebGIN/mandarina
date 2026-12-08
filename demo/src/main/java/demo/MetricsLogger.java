package demo;

import mandarina.core.EngineLog;
import mandarina.core.EngineModule;
import mandarina.core.EngineServices;
import mandarina.core.FreeStep;
import mandarina.core.FrameContext;
import mandarina.core.Metrics;

import java.util.Locale;

/**
 * Log periódico de métricas para la demo sin ventana.
 *
 * <p>En modo ventana el renderer ya muestra el HUD y actualiza el título; este
 * módulo se instala solo en {@code --headless} para no duplicar salida.
 */
@EngineModule(id = "metrics-log", priority = 1100, autoInstall = false)
public final class MetricsLogger implements FreeStep {

    private Metrics metrics;
    private double accumulated;

    @Override
    public void onStart(EngineServices services) {
        metrics = services.require(Metrics.class, "metrics-log");
    }

    @Override
    public void onFrame(FrameContext frame) {
        accumulated += frame.frameDeltaSeconds();
        if (accumulated < 1.0) {
            return;
        }
        accumulated = 0;
        Metrics.Snapshot snapshot = metrics.snapshot();
        EngineLog.info("metrics", String.format(Locale.ROOT,
                "frames=%d fps=%.1f frame=%.2fms pasos=%d alpha=%.2f pausa=%s",
                snapshot.frames(), snapshot.fps(), snapshot.lastFrameMillis(),
                snapshot.lastSteps(), snapshot.alpha(), snapshot.paused() ? "si" : "no"));
    }
}
