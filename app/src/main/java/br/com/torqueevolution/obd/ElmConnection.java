package br.com.torqueevolution.obd;

import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/** ELM327 transport: Bluetooth Classic SPP and Wi-Fi TCP. */
public final class ElmConnection {
    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private BluetoothSocket bluetoothSocket;
    private Socket wifiSocket;
    private InputStream input;
    private OutputStream output;
    private final Object ioLock = new Object();
    private final AtomicBoolean monitoring = new AtomicBoolean(false);
    private Thread monitorThread;

    public interface MonitorListener { void onLine(String line); void onStopped(String reason); }
    public ElmConnection(android.content.Context ignored) {}

    public boolean connectBluetooth(BluetoothDevice device) {
        close();
        if (device == null) return false;
        // Many low-cost ELM327 adapters expose only an insecure SPP service.
        // Try authenticated RFCOMM first, then the common insecure SPP variant.
        try {
            bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP);
            bluetoothSocket.connect();
        } catch (Exception secureFailure) {
            try { if (bluetoothSocket != null) bluetoothSocket.close(); } catch (Exception ignored) {}
            bluetoothSocket = null;
            try {
                bluetoothSocket = device.createInsecureRfcommSocketToServiceRecord(SPP);
                bluetoothSocket.connect();
            } catch (Exception insecureFailure) { close(); return false; }
        }
        try {
            input = bluetoothSocket.getInputStream();
            output = bluetoothSocket.getOutputStream();
            initialize();
            return true;
        } catch (Exception e) { close(); return false; }
    }
    public boolean connectWifi(String host, int port) {
        close();
        if (host == null || host.trim().isEmpty() || port < 1 || port > 65535) return false;
        try {
            wifiSocket = new Socket(); wifiSocket.connect(new InetSocketAddress(host, port), 5000); wifiSocket.setSoTimeout(1000);
            input = wifiSocket.getInputStream(); output = wifiSocket.getOutputStream(); initialize(); return true;
        } catch (Exception e) { close(); return false; }
    }
    private void initialize() {
        command("ATZ"); command("ATE0"); command("ATL0"); command("ATS1"); command("ATH1"); command("ATSP0");
    }
    public boolean isConnected() { return (bluetoothSocket != null && bluetoothSocket.isConnected()) || (wifiSocket != null && wifiSocket.isConnected() && !wifiSocket.isClosed() && !wifiSocket.isInputShutdown() && !wifiSocket.isOutputShutdown()); }

    /** Bounded request/response command. Do not use for continuous ATMA capture. */
    public String command(String command) {
        synchronized (ioLock) {
            if (monitoring.get()) return "Pare o monitor contínuo antes de enviar outro comando.";
            if (!isConnected() || input == null || output == null) return "Sem conexão com o adaptador.";
            try {
                output.write((command + "\r").getBytes(StandardCharsets.US_ASCII)); output.flush();
                StringBuilder response = new StringBuilder();
                long startedAt = System.currentTimeMillis();
                long lastByteAt = startedAt;
                boolean receivedData = false;
                // Some ELM clones send the prompt late or omit it entirely. Keep a hard
                // deadline, but also finish shortly after the response becomes idle.
                while (System.currentTimeMillis() - startedAt < 5000) {
                    if (input.available() > 0) {
                        int b = input.read();
                        if (b < 0) break;
                        if (b == '>') break;
                        response.append((char) b);
                        receivedData = true;
                        lastByteAt = System.currentTimeMillis();
                    } else {
                        long now = System.currentTimeMillis();
                        if (receivedData && now - lastByteAt >= 350) break;
                        Thread.sleep(10);
                    }
                }
                return response.toString().replace('\r', '\n').replaceAll("\\n{2,}", "\\n").trim();
            } catch (Exception e) { return "Erro de comunicação: " + e.getMessage(); }
        }
    }


    /** Reads adapter identity and the protocol selected by the ELM interface. */
    public String readAdapterInfo() {
        String identity = command("ATI");
        String description = command("AT@1");
        String protocol = command("ATDPN");
        return br.com.torqueevolution.obd.AdapterInfo.format(identity, description, protocol);
    }

    /** Starts continuous monitor capture. Lines are delivered as CR/LF delimited records. */
    public synchronized boolean startMonitor(String command, MonitorListener listener) {
        if (!isConnected() || !monitoring.compareAndSet(false, true)) return false;
        monitorThread = new Thread(() -> {
            StringBuilder line = new StringBuilder();
            String reason = "Monitor encerrado";
            try {
                synchronized (ioLock) { output.write((command + "\r").getBytes(StandardCharsets.US_ASCII)); output.flush(); }
                while (monitoring.get() && isConnected()) {
                    int b;
                    try { b = input.read(); } catch (java.net.SocketTimeoutException timeout) { continue; }
                    if (b < 0) { reason = "Conexão encerrada pelo adaptador"; break; }
                    if (b == '>') { if (line.length() > 0) { if (listener != null) listener.onLine(line.toString().trim()); line.setLength(0); } reason = "Prompt do adaptador recebido"; break; }
                    if (b == '\r' || b == '\n') {
                        if (line.length() > 0) { listener.onLine(line.toString().trim()); line.setLength(0); }
                    } else if (b >= 32 && b <= 126) line.append((char)b);
                }
            } catch (Exception e) { reason = "Falha no monitor: " + e.getMessage(); }
            finally { monitoring.set(false); if (listener != null) listener.onStopped(reason); }
        }, "TorqueEvolution-ELM-Monitor");
        monitorThread.setDaemon(true); monitorThread.start(); return true;
    }
    public void stopMonitor() {
        boolean wasMonitoring = monitoring.getAndSet(false);
        // Send ESC only when ATMA is actually active; otherwise it can pollute
        // the next command/response exchange on inexpensive adapters.
        if (wasMonitoring) {
            synchronized (ioLock) {
                try { if (output != null) { output.write(27); output.flush(); } } catch (Exception ignored) {}
            }
        }
    }
    public boolean isMonitoring() { return monitoring.get(); }

    public void close() {
        stopMonitor();
        try { if (input != null) input.close(); } catch (Exception ignored) {}
        try { if (output != null) output.close(); } catch (Exception ignored) {}
        try { if (bluetoothSocket != null) bluetoothSocket.close(); } catch (Exception ignored) {}
        try { if (wifiSocket != null) wifiSocket.close(); } catch (Exception ignored) {}
        input = null; output = null; bluetoothSocket = null; wifiSocket = null;
    }
}
