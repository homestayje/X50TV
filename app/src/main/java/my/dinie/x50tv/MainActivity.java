package my.dinie.x50tv;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** App di telefon: taip carian / tampal link, kemudian hantar ke skrin kereta. */
public class MainActivity extends Activity {

    private static final Pattern URL = Pattern.compile("https?://\\S+");
    private TextView status;
    private EditText input;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int pad = dp(20);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("X50 TV");
        title.setTextSize(28);
        title.setTextColor(Color.WHITE);
        box.addView(title);

        status = new TextView(this);
        status.setTextSize(15);
        status.setPadding(0, dp(6), 0, dp(16));
        box.addView(status);

        input = new EditText(this);
        input.setHint("Cari YouTube atau tampal link");
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener((v, actionId, event) -> {
            send();
            return true;
        });
        box.addView(input);

        Button sendBtn = new Button(this);
        sendBtn.setText("Hantar ke skrin kereta");
        sendBtn.setOnClickListener(v -> send());
        box.addView(sendBtn);

        Button homeBtn = new Button(this);
        homeBtn.setText("Balik ke menu utama");
        homeBtn.setOnClickListener(v -> {
            CarBridge.open(WebRenderer.HOME);
            toast("Menu utama dibuka di kereta");
        });
        box.addView(homeBtn);

        TextView help = new TextView(this);
        help.setTextSize(14);
        help.setPadding(0, dp(24), 0, 0);
        help.setText("Cara guna:\n"
                + "1. Buka app Android Auto di telefon > Settings > ketik 'Version' 10 kali "
                + "> menu titik tiga > Developer settings > hidupkan 'Unknown sources'.\n"
                + "2. Sambung telefon ke X50 (kabel atau wireless).\n"
                + "3. Di skrin kereta, buka senarai app dan pilih 'X50 TV'.\n"
                + "4. Taip carian di sini dan tekan 'Hantar'. Boleh juga tekan Share > X50 TV "
                + "dari app YouTube.\n\n"
                + "Video akan dijeda bila kereta bergerak. Netflix tak boleh dimainkan "
                + "(dilindungi DRM, skrin jadi hitam).");
        box.addView(help);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        setContentView(scroll);

        try {
            requestPermissions(new String[]{"com.google.android.gms.permission.CAR_SPEED"}, 1);
        } catch (Throwable ignored) {
        }

        handleShare(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleShare(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean on = CarBridge.isConnected();
        status.setText(on ? "● Skrin kereta: disambung" : "○ Skrin kereta: belum dibuka");
        status.setTextColor(on ? 0xFF4CAF50 : 0xFFBBBBBB);
    }

    private void handleShare(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
        String text = intent.getStringExtra(Intent.EXTRA_TEXT);
        if (text == null) return;
        Matcher m = URL.matcher(text);
        input.setText(m.find() ? m.group() : text);
        send();
    }

    private void send() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            toast("Taip sesuatu dulu");
            return;
        }
        boolean sent = CarBridge.open(WebRenderer.toUrl(text));
        toast(sent ? "Dihantar ke skrin kereta"
                : "Akan dibuka bila X50 TV dibuka di skrin kereta");
    }

    private void toast(String s) {
        Toast t = Toast.makeText(this, s, Toast.LENGTH_SHORT);
        t.setGravity(Gravity.CENTER, 0, 0);
        t.show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
