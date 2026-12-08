package my.dinie.x50tv;

import android.graphics.Rect;

import androidx.annotation.NonNull;
import androidx.car.app.AppManager;
import androidx.car.app.CarContext;
import androidx.car.app.Screen;
import androidx.car.app.SurfaceCallback;
import androidx.car.app.SurfaceContainer;
import androidx.car.app.hardware.CarHardwareManager;
import androidx.car.app.hardware.common.CarValue;
import androidx.car.app.hardware.common.OnCarDataAvailableListener;
import androidx.car.app.hardware.info.CarInfo;
import androidx.car.app.hardware.info.Speed;
import androidx.car.app.model.Action;
import androidx.car.app.model.ActionStrip;
import androidx.car.app.model.CarIcon;
import androidx.car.app.model.Template;
import androidx.car.app.navigation.model.NavigationTemplate;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.IconCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

/**
 * Skrin utama di kereta. Guna NavigationTemplate supaya dapat "surface" penuh,
 * kemudian WebRenderer lukis browser/video atas surface tu.
 */
public class TvScreen extends Screen implements SurfaceCallback, DefaultLifecycleObserver {

    /** Video dijeda bila laju melebihi nilai ini (km/j). */
    private static final float MOVING_KMH = 5f;

    private final WebRenderer renderer;
    private CarInfo carInfo;
    private OnCarDataAvailableListener<Speed> speedListener;

    public TvScreen(@NonNull CarContext carContext) {
        super(carContext);
        renderer = new WebRenderer(carContext);
        getLifecycle().addObserver(this);
    }

    // ---------- Lifecycle ----------

    @Override
    public void onCreate(@NonNull LifecycleOwner owner) {
        getCarContext().getCarService(AppManager.class).setSurfaceCallback(this);
        CarBridge.attach(renderer);
        startSpeedGuard();
    }

    @Override
    public void onDestroy(@NonNull LifecycleOwner owner) {
        stopSpeedGuard();
        CarBridge.detach(renderer);
        try {
            getCarContext().getCarService(AppManager.class).setSurfaceCallback(null);
        } catch (Throwable ignored) {
        }
        renderer.release();
    }

    // ---------- Butang di skrin kereta ----------

    @NonNull
    @Override
    public Template onGetTemplate() {
        ActionStrip strip = new ActionStrip.Builder()
                .addAction(iconAction(R.drawable.ic_back, renderer::goBack))
                .addAction(iconAction(R.drawable.ic_home, renderer::goHome))
                .addAction(iconAction(R.drawable.ic_reload, renderer::reload))
                .build();

        ActionStrip mapStrip = new ActionStrip.Builder()
                .addAction(Action.PAN)
                .addAction(iconAction(R.drawable.ic_up, () -> renderer.pageScroll(-1)))
                .addAction(iconAction(R.drawable.ic_down, () -> renderer.pageScroll(1)))
                .build();

        return new NavigationTemplate.Builder()
                .setActionStrip(strip)
                .setMapActionStrip(mapStrip)
                .build();
    }

    private Action iconAction(int drawableRes, Runnable onClick) {
        CarIcon icon = new CarIcon.Builder(
                IconCompat.createWithResource(getCarContext(), drawableRes)).build();
        return new Action.Builder()
                .setIcon(icon)
                .setOnClickListener(onClick::run)
                .build();
    }

    // ---------- Surface & sentuhan ----------

    @Override
    public void onSurfaceAvailable(@NonNull SurfaceContainer surfaceContainer) {
        renderer.onSurfaceAvailable(surfaceContainer);
    }

    @Override
    public void onSurfaceDestroyed(@NonNull SurfaceContainer surfaceContainer) {
        renderer.onSurfaceDestroyed();
    }

    @Override
    public void onVisibleAreaChanged(@NonNull Rect visibleArea) {
        renderer.setVisibleArea(visibleArea);
    }

    @Override
    public void onClick(float x, float y) {
        renderer.tap(x, y);
    }

    @Override
    public void onScroll(float distanceX, float distanceY) {
        renderer.scroll(distanceX, distanceY);
    }

    @Override
    public void onScale(float focusX, float focusY, float scaleFactor) {
        renderer.zoom(scaleFactor);
    }

    // ---------- Keselamatan: jeda video bila bergerak ----------

    private void startSpeedGuard() {
        try {
            CarHardwareManager hw = getCarContext().getCarService(CarHardwareManager.class);
            carInfo = hw.getCarInfo();
            speedListener = speed -> {
                Float mps = valueOf(speed.getDisplaySpeedMetersPerSecond());
                if (mps == null) mps = valueOf(speed.getRawSpeedMetersPerSecond());
                if (mps != null) renderer.setMoving(Math.abs(mps) * 3.6f > MOVING_KMH);
            };
            carInfo.addSpeedListener(
                    ContextCompat.getMainExecutor(getCarContext()), speedListener);
        } catch (Throwable t) {
            // Kereta / Android Auto tak beri data laju. Ciri ini tak aktif.
            carInfo = null;
            speedListener = null;
        }
    }

    private void stopSpeedGuard() {
        try {
            if (carInfo != null && speedListener != null) {
                carInfo.removeSpeedListener(speedListener);
            }
        } catch (Throwable ignored) {
        }
    }

    private static Float valueOf(CarValue<Float> v) {
        if (v == null || v.getStatus() != CarValue.STATUS_SUCCESS) return null;
        return v.getValue();
    }
}
