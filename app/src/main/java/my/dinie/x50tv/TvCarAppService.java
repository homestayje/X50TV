package my.dinie.x50tv;

import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.car.app.CarAppService;
import androidx.car.app.Screen;
import androidx.car.app.Session;
import androidx.car.app.validation.HostValidator;

/** Pintu masuk yang Android Auto panggil bila app dibuka di skrin kereta. */
public class TvCarAppService extends CarAppService {

    @NonNull
    @Override
    public HostValidator createHostValidator() {
        // App ini di-sideload (bukan dari Play Store), jadi terima semua host Android Auto.
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR;
    }

    @NonNull
    @Override
    public Session onCreateSession() {
        return new Session() {
            @NonNull
            @Override
            public Screen onCreateScreen(@NonNull Intent intent) {
                return new TvScreen(getCarContext());
            }
        };
    }
}
