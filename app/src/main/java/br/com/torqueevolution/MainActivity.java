package br.com.torqueevolution;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.ViewGroup;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import br.com.torqueevolution.obd.ElmConnection;
import br.com.torqueevolution.data.J1939Catalog;
import br.com.torqueevolution.data.J1939FrameParser;
import br.com.torqueevolution.obd.ObdResponseParser;
import br.com.torqueevolution.obd.DtcCatalog;
import java.util.concurrent.atomic.AtomicBoolean;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;

/** First native Android shell for Torque Evolution. */
public class MainActivity extends Activity {
    private final int bg = Color.rgb(15, 17, 21), panel = Color.rgb(29, 33, 40), red = Color.rgb(235, 55, 65), muted = Color.rgb(155, 164, 176);
    private LinearLayout root, content;
    private TextView connectionStatus, pageTitle;
    private ElmConnection connection;
    private String currentPage = "INÍCIO";
    private final AtomicBoolean livePolling = new AtomicBoolean(false);
    private TextView liveOutput;
    private final Map<Integer, LiveGaugeView> liveGauges = new HashMap<>();
    private final Map<String, TextView> navItems = new HashMap<>();
    private LinearLayout gaugeGrid;
    private final List<Integer> dashboardPids = new ArrayList<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        connection = new ElmConnection(this);
        new Thread(() -> { try { J1939Catalog.load(getAssets()); } catch (Exception ignored) {} }).start();
        buildShell(); navigate("TEMPO REAL");
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        LinearLayout header = new LinearLayout(this);
        header.setPadding(dp(20), dp(18), dp(20), dp(14));
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.rgb(19, 22, 27));
        LinearLayout brandBlock = new LinearLayout(this);
        brandBlock.setOrientation(LinearLayout.VERTICAL);
        TextView brand = text("TORQUE EVOLUTION", 16, Color.WHITE, true);
        brand.setLetterSpacing(0.07f);
        TextView edition = text("VEHICLE DIAGNOSTICS", 9, muted, true);
        edition.setLetterSpacing(0.13f);
        brandBlock.addView(brand);
        brandBlock.addView(edition);
        header.addView(brandBlock, new LinearLayout.LayoutParams(0, -2, 1));
        connectionStatus = text("● OFFLINE", 10, red, true);
        connectionStatus.setPadding(dp(11), dp(8), dp(11), dp(8));
        android.graphics.drawable.GradientDrawable statusBg = new android.graphics.drawable.GradientDrawable();
        statusBg.setColor(Color.rgb(48, 27, 31));
        statusBg.setCornerRadius(dp(18));
        connectionStatus.setBackground(statusBg);
        header.addView(connectionStatus);
        root.addView(header);
        pageTitle = text("PAINEL", 11, muted, true);
        pageTitle.setLetterSpacing(0.12f);
        pageTitle.setPadding(dp(20), dp(15), dp(20), dp(7));
        root.addView(pageTitle);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(8), dp(16), dp(18));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        HorizontalScrollView navScroll = new HorizontalScrollView(this);
        navScroll.setHorizontalScrollBarEnabled(false);
        navScroll.setBackgroundColor(Color.rgb(19, 22, 27));
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setPadding(dp(10), dp(9), dp(10), dp(9));
        for (String tab : new String[]{"INÍCIO", "TEMPO REAL", "DIAGNÓSTICO", "CODING", "J1939", "CAN"}) {
            TextView item = text(tab, 10, Color.rgb(205, 210, 218), true);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(15), dp(11), dp(15), dp(11));
            item.setBackground(navPill("INÍCIO".equals(tab)));
            navItems.put(tab, item);
            item.setOnClickListener(v -> navigate(tab));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(dp(3), 0, dp(3), 0);
            nav.addView(item, lp);
        }
        navScroll.addView(nav);
        root.addView(navScroll);
        setContentView(root);
    }

    private android.graphics.drawable.GradientDrawable navPill(boolean selected) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(selected ? Color.rgb(132, 35, 45) : Color.TRANSPARENT);
        d.setCornerRadius(dp(12));
        if (selected) d.setStroke(dp(1), Color.rgb(235, 85, 94));
        return d;
    }
    private void navigate(String page) {
        currentPage = page; pageTitle.setText(page);
        for (Map.Entry<String, TextView> entry : navItems.entrySet()) {
            boolean selected = entry.getKey().equals(page);
            entry.getValue().setBackground(navPill(selected));
            entry.getValue().setTextColor(selected ? Color.WHITE : muted);
        }
        if ("INÍCIO".equals(page)) showHome();
        else if ("TEMPO REAL".equals(page)) showDashboard();
        else if ("DIAGNÓSTICO".equals(page)) showDiagnostics();
        else if ("CODING".equals(page)) showCoding();
        else if ("J1939".equals(page)) showJ1939();
        else showCan();
    }
    private void clear() { content.removeAllViews(); }

    private void showHome() {
        clear();
        TextView eyebrow = text("CENTRAL DE DIAGNÓSTICO", 10, red, true);
        eyebrow.setLetterSpacing(0.15f);
        eyebrow.setPadding(dp(2), dp(6), 0, dp(5));
        content.addView(eyebrow);
        TextView heading = text("Seu veículo.\nSob controle.", 29, Color.WHITE, true);
        heading.setLineSpacing(0, 1.02f);
        content.addView(heading);
        TextView subtitle = text("Monitore parâmetros, identifique falhas e acompanhe a saúde do motor.", 12, muted, false);
        subtitle.setPadding(0, dp(8), 0, dp(17));
        content.addView(subtitle);
        LinearLayout vehicleCard = new LinearLayout(this);
        vehicleCard.setOrientation(LinearLayout.VERTICAL);
        vehicleCard.setPadding(dp(17), dp(15), dp(17), dp(15));
        vehicleCard.setBackground(roundPanel());
        LinearLayout vehicleTop = new LinearLayout(this);
        vehicleTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView vehicleLabel = text("VEÍCULO ATUAL", 10, muted, true);
        vehicleLabel.setLetterSpacing(0.1f);
        vehicleTop.addView(vehicleLabel, new LinearLayout.LayoutParams(0, -2, 1));
        TextView profile = text("EDITAR  ›", 10, Color.rgb(235, 85, 94), true);
        vehicleTop.addView(profile);
        profile.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Perfil do veículo")
                .setMessage("O perfil será associado à identificação da ECU e aos dados do veículo.")
                .setPositiveButton("OK", null).show());
        vehicleCard.addView(vehicleTop);
        TextView vehicleName = text("Meu veículo", 18, Color.WHITE, true);
        vehicleName.setPadding(0, dp(8), 0, dp(3));
        vehicleCard.addView(vehicleName);
        TextView vehicleHint = text("Conecte um adaptador OBD-II para identificar a ECU.", 11, muted, false);
        vehicleCard.addView(vehicleHint);
        content.addView(vehicleCard, bottomParams(0, dp(14)));
        TextView section = text("FERRAMENTAS", 10, muted, true);
        section.setLetterSpacing(0.13f);
        section.setPadding(dp(2), dp(5), 0, dp(9));
        content.addView(section);
        GridLayout menu = new GridLayout(this);
        menu.setColumnCount(2);
        menu.setUseDefaultMargins(false);
        String[][] items = {
                {"◉", "Tempo real\nSensores e indicadores", "TEMPO REAL"},
                {"⚠", "Diagnóstico\nCódigos e monitores", "DIAGNÓSTICO"},
                {"⌁", "Adaptador\nBluetooth e Wi-Fi", "ADAPTADOR"},
                {"▥", "Resultados\nTestes de emissões", "RESULTADOS"},
                {"⌖", "Mapa\nPercurso e localização", "MAPA"},
                {"▤", "Gráficos\nHistórico dos sensores", "GRÁFICOS"},
                {"⚙", "Plugins\nExtensões do aplicativo", "PLUGINS"},
                {"⌘", "Coding\nPersonalização de módulos", "CODING"},
                {"?", "Ajuda\nComo usar o aplicativo", "AJUDA"}
        };
        for (String[] item : items) {
            View tile = homeTile(item[0], item[1], item[2]);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0;
            lp.height = dp(106);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            menu.addView(tile, lp);
        }
        content.addView(menu, new LinearLayout.LayoutParams(-1, -2));
        TextView connectLabel = text("CONEXÃO DO ADAPTADOR", 10, muted, true);
        connectLabel.setLetterSpacing(0.12f);
        connectLabel.setPadding(dp(2), dp(14), 0, dp(8));
        content.addView(connectLabel);
        LinearLayout connectRow = new LinearLayout(this);
        Button bt = button("BLUETOOTH");
        bt.setOnClickListener(v -> chooseBluetooth());
        Button wifi = button("WI-FI");
        wifi.setOnClickListener(v -> wifiDialog());
        connectRow.addView(bt, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams wifiLp = new LinearLayout.LayoutParams(0, -2, 1);
        wifiLp.leftMargin = dp(8);
        connectRow.addView(wifi, wifiLp);
        content.addView(connectRow);
    }
    private View homeTile(String symbol, String label, String action) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(14), dp(12), dp(12), dp(12));
        tile.setBackground(roundPanel());
        TextView icon = text(symbol, 23, "⚠".equals(symbol) ? Color.rgb(245, 184, 72) : red, true);
        icon.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable iconBg = new android.graphics.drawable.GradientDrawable();
        iconBg.setColor(Color.rgb(49, 29, 34));
        iconBg.setCornerRadius(dp(12));
        icon.setBackground(iconBg);
        tile.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView caption = text(label, 11, Color.WHITE, true);
        caption.setGravity(Gravity.CENTER_VERTICAL);
        caption.setLineSpacing(dp(2), 1.0f);
        caption.setPadding(0, dp(8), 0, 0);
        tile.addView(caption);
        tile.setOnClickListener(v -> openHomeAction(action));
        return tile;
    }
    private View homeCenterGauge() {
        LinearLayout holder = new LinearLayout(this);
        holder.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable circle = new android.graphics.drawable.GradientDrawable();
        circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        circle.setColor(Color.rgb(38, 40, 44));
        circle.setStroke(dp(5), Color.rgb(130, 133, 138));
        TextView gauge = text("Accel\n0.0\n\n●", 21, Color.WHITE, true);
        gauge.setGravity(Gravity.CENTER);
        gauge.setBackground(circle);
        holder.addView(gauge, new LinearLayout.LayoutParams(dp(108), dp(108)));
        holder.setOnClickListener(v -> navigate("TEMPO REAL"));
        return holder;
    }

    private void openHomeAction(String action) {
        switch (action) {
            case "TEMPO REAL": navigate("TEMPO REAL"); break;
            case "DIAGNÓSTICO": navigate("DIAGNÓSTICO"); break;
            case "CODING": navigate("CODING"); break;
            case "ADAPTADOR":
                new AlertDialog.Builder(this).setTitle("Status do adaptador")
                        .setMessage(connection.isConnected() ? "Adaptador conectado." : "Nenhum adaptador conectado.")
                        .setPositiveButton("Bluetooth", (d,w) -> chooseBluetooth())
                        .setNeutralButton("Wi-Fi", (d,w) -> wifiDialog())
                        .setNegativeButton("Fechar", null).show(); break;
            case "GRÁFICOS": showGraphs(); break;
            case "RESULTADOS": showTestResults(); break;
            case "MAPA": showMapPlaceholder(); break;
            case "AJUDA": showHelp(); break;
            case "PLUGINS": showPlugins(); break;
        }
    }

    private void showDashboard() {
        clear();
        liveGauges.clear();
        TextView section = text("PAINEL DE INSTRUMENTOS", 11, muted, true);
        section.setLetterSpacing(0.12f);
        section.setPadding(dp(2), dp(4), 0, dp(12));
        content.addView(section);

        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setPadding(dp(13), dp(10), dp(13), dp(10));
        status.setBackground(roundPanel());
        TextView state = text(connection.isConnected() ? "● ADAPTADOR CONECTADO" : "● AGUARDANDO ADAPTADOR", 10,
                connection.isConnected() ? Color.rgb(91, 205, 133) : Color.rgb(235, 174, 76), true);
        status.addView(state, new LinearLayout.LayoutParams(0, -2, 1));
        status.addView(text("OBD-II", 10, muted, true));
        content.addView(status, bottomParams(0, dp(12)));

        gaugeGrid = new LinearLayout(this);
        gaugeGrid.setOrientation(LinearLayout.VERTICAL);
        content.addView(gaugeGrid);
        SharedPreferences prefs = getSharedPreferences("dashboard", MODE_PRIVATE);
        String saved = prefs.getString("pids", "12,13,5,66");
        dashboardPids.clear();
        for (String token : saved.split(",")) {
            try { int pid = Integer.parseInt(token.trim()); if (pid >= 0 && pid <= 255 && !dashboardPids.contains(pid)) dashboardPids.add(pid); }
            catch (Exception ignored) {}
        }
        if (dashboardPids.isEmpty()) { dashboardPids.add(12); dashboardPids.add(13); dashboardPids.add(5); dashboardPids.add(66); }
        rebuildGaugeGrid();

        Button add = button("+ ADICIONAR INSTRUMENTO");
        add.setOnClickListener(v -> showGaugePicker());
        content.addView(add);
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button connect = button("CONECTAR");
        connect.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Conectar adaptador")
                .setItems(new String[]{"Bluetooth", "Wi-Fi"}, (d, w) -> { if (w == 0) chooseBluetooth(); else wifiDialog(); }).show());
        Button pause = button("PAUSAR");
        pause.setOnClickListener(v -> { livePolling.set(false); toast("Leitura pausada."); });
        actions.addView(connect, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams pauseLp = new LinearLayout.LayoutParams(0, -2, 1);
        pauseLp.leftMargin = dp(8);
        actions.addView(pause, pauseLp);
        content.addView(actions);
        liveOutput = text("Aguardando dados da ECU. Conecte o adaptador para iniciar a leitura automática.", 12, muted, false);
        liveOutput.setPadding(dp(14), dp(13), dp(14), dp(13));
        liveOutput.setBackground(roundPanel());
        content.addView(liveOutput);
    }

    private void rebuildGaugeGrid() {
        if (gaugeGrid == null) return;
        gaugeGrid.removeAllViews();
        liveGauges.clear();
        for (int i = 0; i < dashboardPids.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            int first = dashboardPids.get(i);
            row.addView(gaugeForPid(first), new LinearLayout.LayoutParams(0, dp(188), 1));
            if (i + 1 < dashboardPids.size())
                row.addView(gaugeForPid(dashboardPids.get(i + 1)), new LinearLayout.LayoutParams(0, dp(188), 1));
            else row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(188), 1));
            gaugeGrid.addView(row);
        }
    }

    private View gaugeForPid(int pid) {
        String[] names = {"Carga calculada","Temperatura do motor","RPM","Velocidade","Avanço da ignição","Fluxo de ar","Posição do acelerador","Tensão do módulo"};
        int[] ids = {0x04,0x05,0x0C,0x0D,0x0E,0x10,0x11,0x42};
        String[] units = {"%","°C","rpm","km/h","°","g/s","%","V"};
        float[] max = {100,150,8000,240,64,655,100,18};
        for (int i=0;i<ids.length;i++) if(ids[i]==pid) {
            final String gaugeName = names[i];
            LiveGaugeView view = new LiveGaugeView(gaugeName, "—", units[i], max[i]);
            liveGauges.put(pid, view);
            view.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this).setTitle(gaugeName).setItems(new String[]{"Remover instrumento"}, (d,w) -> {
                    dashboardPids.remove(Integer.valueOf(pid));
                    getSharedPreferences("dashboard", MODE_PRIVATE).edit().putString("pids", joinPids()).apply();
                    rebuildGaugeGrid();
                }).show();
                return true;
            });
            return view;
        }
        LiveGaugeView fallback = new LiveGaugeView("PID " + String.format(java.util.Locale.US,"%02X",pid), "—", "raw", 255);
        liveGauges.put(pid, fallback);
        return fallback;
    }

    private String joinPids() {
        StringBuilder value = new StringBuilder();
        for (int pid : dashboardPids) { if (value.length()>0) value.append(','); value.append(pid); }
        return value.toString();
    }

    private void showGaugePicker() {
        String[] labels = {"Carga calculada (%)","Temperatura do motor (°C)","RPM","Velocidade (km/h)","Avanço da ignição (°)","Fluxo de ar (g/s)","Posição do acelerador (%)","Tensão do módulo (V)"};
        int[] pids = {0x04,0x05,0x0C,0x0D,0x0E,0x10,0x11,0x42};
        boolean[] checked = new boolean[pids.length];
        for(int i=0;i<pids.length;i++) checked[i]=dashboardPids.contains(pids[i]);
        new AlertDialog.Builder(this).setTitle("Adicionar instrumentos")
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                    int pid=pids[which];
                    if(isChecked && !dashboardPids.contains(pid)) dashboardPids.add(pid);
                    else if(!isChecked) dashboardPids.remove(Integer.valueOf(pid));
                })
                .setNegativeButton("CANCELAR", null)
                .setPositiveButton("APLICAR", (dialog,which) -> {
                    getSharedPreferences("dashboard", MODE_PRIVATE).edit().putString("pids",joinPids()).apply();
                    rebuildGaugeGrid();
                }).show();
    }

    private void showGraphs() {
        clear(); cardTitle("GRÁFICOS EM TEMPO REAL");
        addOutput("A tela de gráficos está preparada para receber séries de sensores. A plotagem contínua será habilitada após integrar o histórico temporal de cada PID.");
        Button back = button("VOLTAR AO INÍCIO"); back.setOnClickListener(v -> navigate("INÍCIO")); content.addView(back);
    }
    private void showTestResults() {
        clear(); cardTitle("RESULTADOS DOS TESTES");
        Button readiness = button("LER MONITORES DE EMISSÕES"); readiness.setOnClickListener(v ->
                new Thread(() -> { String value = ObdResponseParser.parseReadiness(connection.command("0101")); runOnUiThread(() -> addOutput(value)); }).start());
        content.addView(readiness);
        addOutput("Os resultados exibidos dependem dos testes que a ECU declara como suportados.");
    }
    private void showMapPlaceholder() {
        clear(); cardTitle("MAPA / PERCURSO");
        addOutput("O mapa será exibido quando houver uma fonte de localização autorizada. Esta versão não inventa posição ou percurso.");
        Button back = button("VOLTAR AO INÍCIO"); back.setOnClickListener(v -> navigate("INÍCIO")); content.addView(back);
    }
    private void showHelp() {
        clear(); cardTitle("AJUDA");
        addOutput("1. Pareie o ELM327 nas configurações do Android.\n2. Conecte por Bluetooth ou Wi-Fi.\n3. A leitura OBD-II começa automaticamente.\n4. Use Diagnóstico para consultar DTCs e monitores.\n\nAlguns módulos exigem protocolos específicos do fabricante.");
    }
    private void showPlugins() {
        clear(); cardTitle("PLUGINS");
        addOutput("Área de extensões do Torque Evolution. Plugins externos serão habilitados quando houver uma API segura e documentada.");
    }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }


    private void updateGauge(ObdResponseParser.Reading reading) {
        LiveGaugeView target = liveGauges.get(reading.pid);
        if (target != null) target.setReading(reading.value, reading.unit);
    }

    private final class LiveGaugeView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String label;
        private final float maxValue;
        private String value, unit;
        private float numericValue = -1f;
        LiveGaugeView(String label, String value, String unit, float maxValue) {
            super(MainActivity.this);
            this.label = label; this.value = value; this.unit = unit; this.maxValue = maxValue;
            setBackground(roundPanel());
        }
        void setReading(String value, String unit) {
            this.value = value; this.unit = unit;
            try { this.numericValue = Float.parseFloat(value.replace(",", ".")); }
            catch (Exception ignored) { this.numericValue = -1f; }
            postInvalidate();
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h * 0.52f;
            float radius = Math.min(w * 0.39f, h * 0.34f);
            RectF dial = new RectF(cx-radius, cy-radius, cx+radius, cy+radius);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(dp(7));
            paint.setColor(Color.rgb(61, 67, 74));
            canvas.drawArc(dial, 135, 270, false, paint);
            paint.setColor(Color.rgb(83, 190, 126));
            canvas.drawArc(dial, 135, 190, false, paint);
            paint.setColor(Color.rgb(224, 174, 73));
            canvas.drawArc(dial, 325, 42, false, paint);
            paint.setStrokeWidth(dp(2));
            paint.setColor(Color.rgb(190, 197, 205));
            for (int tick = 0; tick <= 10; tick++) {
                double angle = Math.toRadians(135 + tick * 27);
                float inner = radius - dp(tick % 2 == 0 ? 10 : 6);
                float outer = radius - dp(1);
                canvas.drawLine(cx + (float)Math.cos(angle)*inner, cy + (float)Math.sin(angle)*inner,
                        cx + (float)Math.cos(angle)*outer, cy + (float)Math.sin(angle)*outer, paint);
            }
            if (numericValue >= 0) {
                float fraction = Math.max(0f, Math.min(1f, numericValue / maxValue));
                double angle = Math.toRadians(135 + fraction * 270);
                float needle = radius - dp(13);
                paint.setStrokeWidth(dp(2));
                paint.setColor(Color.rgb(240, 78, 83));
                canvas.drawLine(cx, cy, cx + (float)Math.cos(angle)*needle, cy + (float)Math.sin(angle)*needle, paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx, cy, dp(4), paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(sp(10));
            paint.setColor(muted);
            canvas.drawText(label, cx, dp(19), paint);
            paint.setTextSize(sp(22));
            paint.setColor(Color.WHITE);
            canvas.drawText(value, cx, cy + dp(8), paint);
            paint.setTextSize(sp(10));
            paint.setColor(Color.rgb(105, 196, 143));
            canvas.drawText(unit, cx, cy + dp(25), paint);
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(sp(9));
            paint.setColor(muted);
            canvas.drawText("0", cx-radius+dp(2), cy+radius*0.60f, paint);
            canvas.drawText(String.valueOf((int)maxValue), cx+radius-dp(4), cy+radius*0.60f, paint);
        }
    }

    private float sp(float value) { return value * getResources().getDisplayMetrics().scaledDensity; }
    private android.graphics.drawable.GradientDrawable roundPanel() {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(panel);
        d.setCornerRadius(dp(18));
        d.setStroke(dp(1), Color.rgb(48, 53, 62));
        return d;
    }

    private void showCoding() {
        clear();
        cardTitle("ECU CODING / PERSONALIZAÇÃO");
        addOutput("CENTRAL MULTIMARCA");
        addOutput("Selecione o fabricante para consultar o escopo de diagnóstico e os requisitos de codificação. A compatibilidade real será confirmada pelo VIN, identificação da ECU, ano, plataforma e interface.");
        String[] manufacturers = {
                "Volkswagen", "Audi", "SEAT", "Škoda", "BMW", "MINI", "Mercedes-Benz",
                "Chevrolet", "Opel", "Fiat", "Jeep", "RAM", "Peugeot", "Citroën",
                "Renault", "Dacia", "Toyota", "Lexus", "Honda", "Nissan", "Mitsubishi",
                "Hyundai", "Kia", "Ford", "Volvo", "Subaru", "Suzuki", "BYD",
                "GWM", "Chery", "CAOA Chery", "JAC", "Land Rover", "Porsche",
                "Maserati", "Jaguar", "Outro fabricante"
        };
        Button choose = button("SELECIONAR FABRICANTE");
        choose.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Fabricante do veículo")
                .setItems(manufacturers, (dialog, which) -> showCodingManufacturer(manufacturers[which]))
                .show());
        content.addView(choose);
        Button identify = button("IDENTIFICAR VEÍCULO PELO VIN");
        identify.setOnClickListener(v -> new Thread(() -> {
            String raw = connection.command("0902");
            String parsed = ObdResponseParser.parseVin(raw);
            runOnUiThread(() -> addOutput(parsed.isEmpty()
                    ? "VIN não identificado pela ECU. Verifique a conexão e tente novamente. Resposta: " + raw
                    : "VIN identificado: " + parsed + "\nO VIN será usado como dado de identificação, não como prova isolada de compatibilidade de Coding."));
        }).start());
        content.addView(identify);
        addOutput("CATEGORIAS DO CATÁLOGO");
        addOutput("• Motor e gerenciamento\n• Transmissão e drivetrain\n• ABS / controle de estabilidade\n• Airbag e retenção\n• Carroceria, portas e conforto\n• Painel, iluminação e sinalização\n• Climatização\n• Direção e assistência\n• Bateria, manutenção e calibrações");
        addOutput("SEGURANÇA: nenhuma gravação é executada nesta etapa. Cada função precisará de protocolo e procedimento específico do fabricante, leitura do valor original, backup verificável e rotina de recuperação.");
    }

    private void showCodingManufacturer(String manufacturer) {
        addOutput("FABRICANTE SELECIONADO: " + manufacturer);
        addOutput("Escopo inicial: identificação de módulos e leitura de dados disponíveis. O catálogo de funções será liberado por plataforma e ECU após validação de compatibilidade.");
        addOutput("OBD-II genérico não garante acesso a ABS, airbag, transmissão ou codificação. Alguns veículos exigem interface, gateway, autenticação ou software de serviço específico.");
    }

    private void showDiagnostics() {
        clear(); cardTitle("DIAGNÓSTICO OBD-II");
        Button stored = button("LER FALHAS ARMAZENADAS"); stored.setOnClickListener(v -> runDtc("03", "Falhas armazenadas")); content.addView(stored);
        Button pending = button("LER FALHAS PENDENTES"); pending.setOnClickListener(v -> runDtc("07", "Falhas pendentes")); content.addView(pending);
        Button permanent = button("LER FALHAS PERMANENTES"); permanent.setOnClickListener(v -> runDtc("0A", "Falhas permanentes")); content.addView(permanent);
        Button clearCodes = button("LIMPAR CÓDIGOS DE FALHA"); clearCodes.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Confirmar limpeza").setMessage("O comando 04 pode apagar DTCs e dados associados da ECU. Deseja continuar?").setNegativeButton("Cancelar", null).setPositiveButton("Limpar", (d,w) -> runCommand("04", "Limpeza de DTC")).show()); content.addView(clearCodes);
        Button readiness = button("ATUALIZAR MONITORES DE EMISSÕES"); readiness.setOnClickListener(v -> new Thread(() -> { String raw = connection.command("0101"); String parsed = ObdResponseParser.parseReadiness(raw); runOnUiThread(() -> addOutput(parsed)); }).start()); content.addView(readiness);
        Button vin = button("IDENTIFICAR VEÍCULO (VIN)"); vin.setOnClickListener(v -> new Thread(() -> { String raw = connection.command("0902"); String parsed = ObdResponseParser.parseVin(raw); runOnUiThread(() -> addOutput(parsed.isEmpty() ? "A ECU não forneceu um VIN válido nesta resposta.\nResposta: " + raw : "VIN identificado: " + parsed)); }).start()); content.addView(vin);
        Button freeze = button("LER DADOS CONGELADOS (FREEZE FRAME)"); freeze.setOnClickListener(v -> new Thread(() -> { String raw = connection.command("0202"); String code = ObdResponseParser.parseFreezeFrameDtc(raw); runOnUiThread(() -> addOutput(code.isEmpty() ? "A ECU não informou um DTC de referência para o Freeze Frame.\nResposta: " + raw : "DTC que originou o Freeze Frame: " + DtcCatalog.format(code) + "\nConsulte os PIDs de Mode 02 compatíveis com a ECU para recuperar os demais parâmetros.")); }).start()); content.addView(freeze);
        Button live = button("CONSULTAR PIDs SUPORTADOS"); live.setOnClickListener(v -> runCommand("0100", "PIDs suportados")); content.addView(live);
        addOutput("DTCs armazenados, pendentes e permanentes são consultados separadamente. A disponibilidade depende da ECU e do protocolo OBD-II do veículo.");
    }
    private void showJ1939() {
        clear(); cardTitle("SAE J1939 · CAN 29 BIT / 250 kbit/s");
        addOutput("Base carregada: " + J1939Catalog.count() + " definições SPN. O decodificador de referência está integrado. A leitura em tempo real depende de adaptador e de validar o formato de frame recebido.");
        Button start = button("INICIAR MONITOR J1939"); start.setOnClickListener(v -> { if (!connection.isConnected()) { toast("Conecte um adaptador primeiro."); return; }
            new Thread(() -> { String protocol = connection.command("ATSP A"); runOnUiThread(() -> addOutput("Protocolo J1939: " + protocol));
                boolean started = connection.startMonitor("ATMA", new ElmConnection.MonitorListener() {
                    @Override public void onLine(String line) {
                        if (line == null || line.isEmpty() || line.contains("SEARCHING") || line.contains("STOPPED")) return;
                        J1939FrameParser.Frame frame = J1939FrameParser.parseElmLine(line);
                        if (frame == null) { runOnUiThread(() -> addOutput("CAN bruto: " + line)); return; }
                        List<br.com.torqueevolution.data.TorqueProJ1939Decoder.DecodedSPN> decoded = J1939Catalog.decode(frame.payload, frame.pgn, frame.sourceAddress);
                        StringBuilder report = new StringBuilder(String.format(java.util.Locale.US, "CAN ID %s | PGN %d | SA %d | %d bytes", frame.idHex(), frame.pgn, frame.sourceAddress, frame.payload.length()/2));
                        if (decoded != null) for (br.com.torqueevolution.data.TorqueProJ1939Decoder.DecodedSPN item : decoded) {
                            report.append("\nSPN ").append(item.definition.spn).append(" · ").append(item.definition.description).append(": ");
                            report.append(item.displayText != null ? item.displayText : (item.value != null ? item.value : "N/A"));
                        }
                        String output = report.toString(); runOnUiThread(() -> addOutput(output));
                    }
                    @Override public void onStopped(String reason) { runOnUiThread(() -> addOutput("Monitor J1939: " + reason)); }
                }); if (!started) runOnUiThread(() -> toast("Não foi possível iniciar o monitor."));
            }).start(); }); content.addView(start);
        Button stop = button("PARAR MONITOR J1939"); stop.setOnClickListener(v -> connection.stopMonitor()); content.addView(stop);
        Button disconnect = button("DESCONECTAR ADAPTADOR"); disconnect.setOnClickListener(v -> { livePolling.set(false); connection.close(); setConnected(false); }); content.addView(disconnect);
    }
    private void showCan() {
        clear(); cardTitle("CAN MONITOR"); addOutput("Monitor CAN em desenvolvimento. A captura bruta será apresentada com timestamp, identificador, DLC e payload quando o adaptador fornecer frames em formato compatível.");
        Button monitor = button("ATIVAR MONITOR ATMA"); monitor.setOnClickListener(v -> { if (connection.isConnected()) connection.startMonitor("ATMA", new ElmConnection.MonitorListener() { public void onLine(String line) { runOnUiThread(() -> addOutput(line)); } public void onStopped(String reason) { runOnUiThread(() -> addOutput(reason)); } }); else toast("Conecte um adaptador primeiro."); }); content.addView(monitor);
        Button stop = button("PARAR CAPTURA"); stop.setOnClickListener(v -> connection.stopMonitor()); content.addView(stop);
    }

    private void chooseBluetooth() {
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) { requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 44); return; }
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter(); if (adapter == null) { toast("Bluetooth não disponível neste aparelho."); return; }
        try {
            Set<BluetoothDevice> bonded = adapter.getBondedDevices(); List<BluetoothDevice> devices = new ArrayList<>(); List<String> labels = new ArrayList<>();
            for (BluetoothDevice d : bonded) { devices.add(d); labels.add(d.getName() + "\n" + d.getAddress()); }
            if (devices.isEmpty()) { toast("Nenhum dispositivo pareado. Pareie o ELM327 nas configurações do Android."); return; }
            new AlertDialog.Builder(this).setTitle("Selecione o adaptador pareado").setItems(labels.toArray(new String[0]), (dialog, which) -> new Thread(() -> { boolean ok = connection.connectBluetooth(devices.get(which)); String adapterInfo = ok ? connection.readAdapterInfo() : ""; runOnUiThread(() -> { setConnected(ok); if (ok) { addOutput(adapterInfo); toast("Bluetooth conectado — adaptador identificado"); startLivePolling(); } else toast("Falha na conexão Bluetooth"); }); }).start()).show();
        } catch (SecurityException e) { toast("Permissão Bluetooth não concedida."); }
    }
    private void wifiDialog() {
        LinearLayout form = new LinearLayout(this); form.setPadding(20, 8, 20, 4); form.setOrientation(LinearLayout.VERTICAL);
        EditText host = new EditText(this); host.setSingleLine(); host.setHint("IP do adaptador (ex.: 192.168.0.10)"); host.setText("192.168.0.10"); form.addView(host);
        EditText port = new EditText(this); port.setSingleLine(); port.setInputType(2); port.setHint("Porta TCP"); port.setText("35000"); form.addView(port);
        new AlertDialog.Builder(this).setTitle("Conexão Wi-Fi").setView(form).setNegativeButton("Cancelar", null).setPositiveButton("Conectar", (d,w) -> {
            String hostValue = host.getText().toString().trim();
            int portValue;
            try { portValue = Integer.parseInt(port.getText().toString().trim()); }
            catch (NumberFormatException ex) { toast("Informe uma porta TCP válida."); return; }
            if (hostValue.isEmpty() || portValue < 1 || portValue > 65535) { toast("IP/host e porta são obrigatórios. Porta válida: 1–65535."); return; }
            new Thread(() -> { boolean ok = connection.connectWifi(hostValue, portValue); String adapterInfo = ok ? connection.readAdapterInfo() : ""; runOnUiThread(() -> { setConnected(ok); if (ok) { addOutput(adapterInfo); toast("Wi-Fi conectado — adaptador identificado"); startLivePolling(); } else toast("Falha na conexão Wi-Fi. Confira IP, porta e rede do adaptador."); }); }).start();
        }).show();
    }

    private void startLivePolling() {
        if (!connection.isConnected()) { toast("Conecte um adaptador primeiro."); return; }
        if (!livePolling.compareAndSet(false, true)) return;
        new Thread(() -> {
            // Detecta blocos de PIDs suportados e prontidão; consultas serializadas pelo transporte.
            List<Integer> supported = new ArrayList<>();
            // Mode 01 bitmap blocks are chained: request the next block only when
            // the previous bitmap advertises its continuation PID (20/40/60/80).
            String[] bases = {"0100", "0120", "0140", "0160", "0180"};
            int[] continuationPids = {0x20, 0x40, 0x60, 0x80};
            for (int index = 0; index < bases.length && livePolling.get(); index++) {
                String response = connection.command(bases[index]);
                List<Integer> block = ObdResponseParser.parseSupportedPids(response);
                supported.addAll(block);
                if (index < continuationPids.length && !block.contains(continuationPids[index])) break;
            }
            // Consulta todos os PIDs padronizados conhecidos pelo decodificador, limitados
            // ao bitmap anunciado pela ECU. Isso evita enviar comandos para PIDs não suportados.
            int[] decodable = {0x04,0x05,0x06,0x07,0x08,0x09,0x0A,0x0B,0x0C,0x0D,0x0E,0x0F,
                    0x10,0x11,0x14,0x15,0x16,0x17,0x18,0x19,0x1A,0x1B,0x1C,
                    0x1E,0x1F,0x21,0x22,0x23,0x2C,0x2D,0x2E,0x2F,0x30,0x31,0x32,0x33,
                    0x3C,0x3D,0x3E,0x3F,0x42,0x43,0x45,0x46,0x47,0x48,0x49,0x4A,0x4B,
                    0x4C,0x4D,0x4E,0x51,0x52,0x5B,0x5C,0x5E,0x61,0x62,0x63,0x66};
            List<Integer> pollPids = new ArrayList<>();
            for (int pid : decodable) if (supported.contains(pid)) pollPids.add(pid);
            // Do not probe guessed PIDs when the ECU did not provide a valid support bitmap.
            // This prevents false sensor values and unnecessary requests to unsupported ECUs.
            if (pollPids.isEmpty()) {
                livePolling.set(false);
                runOnUiThread(() -> {
                    if (liveOutput != null && "TEMPO REAL".equals(currentPage))
                        liveOutput.setText("A ECU não informou PIDs suportados válidos.\nVerifique a compatibilidade OBD-II, o protocolo e o adaptador.");
                    toast("ECU sem bitmap OBD-II válido; leitura automática pausada.");
                });
                return;
            }
            while (livePolling.get() && connection.isConnected()) {
                StringBuilder report = new StringBuilder("LEITURA AUTOMÁTICA OBD-II\n");
                report.append("PIDs identificados: ").append(supported.isEmpty() ? "bitmap indisponível; consulta básica" : supported.size()).append("\n");
                String readiness = connection.command("0101");
                report.append(ObdResponseParser.parseReadiness(readiness)).append("\n\n");
                boolean gotValue = false;
                for (int pid : pollPids) {
                    if (!livePolling.get()) break;
                    String raw = connection.command(String.format(java.util.Locale.US, "01%02X", pid));
                    List<ObdResponseParser.Reading> readings = ObdResponseParser.parsePidResponse(raw);
                    if (!readings.isEmpty()) gotValue = true;
                    for (ObdResponseParser.Reading reading : readings) {
                        report.append(reading.name).append(": ").append(reading.value).append(" ").append(reading.unit).append("\n");
                        runOnUiThread(() -> updateGauge(reading));
                    }
                }
                String text = report.toString().trim();
                runOnUiThread(() -> { if (liveOutput != null && "TEMPO REAL".equals(currentPage)) liveOutput.setText(text); });
                try { Thread.sleep(gotValue ? 1200 : 2000); } catch (InterruptedException ignored) { break; }
            }
            livePolling.set(false);
        }, "TorqueEvolution-OBD-Poll").start();
    }

    private void runDtc(String service, String label) {
        new Thread(() -> {
            String raw = connection.command(service);
            List<String> codes = ObdResponseParser.parseDtcs(raw);
            StringBuilder report = new StringBuilder();
            if (codes.isEmpty()) {
                report.append(label).append(": nenhum código interpretável.\nResposta: ").append(raw);
            } else {
                report.append(label).append(" (").append(codes.size()).append("):");
                for (String code : codes) report.append("\n\n").append(DtcCatalog.format(code));
                report.append("\n\nAs descrições são referências genéricas. Confirme a definição e o procedimento no manual técnico do veículo.");
            }
            String result = report.toString();
            runOnUiThread(() -> addOutput(result));
        }, "TorqueEvolution-DTC").start();
    }

    private void runCommand(String cmd, String label) { new Thread(() -> { String result = connection.command(cmd); runOnUiThread(() -> addOutput(label + ":\n" + result)); }).start(); }
    private void setConnected(boolean ok) { connectionStatus.setText(ok ? "● CONECTADO" : "● DESCONECTADO"); connectionStatus.setTextColor(ok ? Color.rgb(70, 210, 130) : red); }
    private void cardTitle(String s) {
        TextView t = text(s, 17, Color.WHITE, true);
        t.setLetterSpacing(0.01f);
        t.setPadding(dp(2), dp(10), dp(2), dp(14));
        content.addView(t);
    }
    private void addOutput(String s) {
        TextView t = text(s, 13, Color.rgb(218, 223, 231), false);
        t.setLineSpacing(dp(3), 1.0f);
        t.setPadding(dp(16), dp(15), dp(16), dp(15));
        t.setBackground(roundPanel());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(10);
        content.addView(t, p);
    }
    private TextView text(String s, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t; }
    private LinearLayout.LayoutParams bottomParams(int top, int bottom) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = top; p.bottomMargin = bottom; return p; }
    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(12);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setLetterSpacing(0.015f);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(50));
        b.setPadding(dp(16), dp(12), dp(16), dp(12));
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setColor(Color.rgb(115, 34, 44));
        shape.setCornerRadius(dp(14));
        shape.setStroke(dp(1), Color.rgb(157, 55, 65));
        b.setBackground(shape);
        b.setElevation(dp(2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(10);
        b.setLayoutParams(p);
        return b;
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) { super.onRequestPermissionsResult(requestCode, permissions, results); if (requestCode == 44 && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) chooseBluetooth(); else toast("Permissão Bluetooth necessária."); }
    @Override protected void onDestroy() { livePolling.set(false); if (connection != null) { connection.stopMonitor(); connection.close(); } super.onDestroy(); }
}
