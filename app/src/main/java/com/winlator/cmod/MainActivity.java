       package com.winlator.cmod;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;

import androidx.annotation.IntRange;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.box64.Box64Preset;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.DefaultVersion;
import com.winlator.cmod.core.OpenGLDriverDefaults;
import com.winlator.cmod.core.PreloaderDialog;
import com.winlator.cmod.core.WineInfo;
import com.winlator.cmod.core.WineRuntimeGuard;
import com.winlator.cmod.fexcore.FEXCorePreset;
import com.winlator.cmod.services.NotificationService;
import com.winlator.cmod.xenvironment.ImageFs;
import com.winlator.cmod.xenvironment.ImageFsInstaller;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    public static final @IntRange(from = 1, to = 19) byte CONTAINER_PATTERN_COMPRESSION_LEVEL = 9;
    public static final int PERMISSION_WRITE_EXTERNAL_STORAGE_REQUEST_CODE = 500;
    public static final int PERMISSION_POST_NOTIFICATIONS_REQUEST_CODE = 501;
    public static final byte OPEN_FILE_REQUEST_CODE = 2;
    public static final byte EDIT_INPUT_CONTROLS_REQUEST_CODE = 3;
    public static final byte OPEN_DIRECTORY_REQUEST_CODE = 4;
    public static final byte OPEN_IMAGE_REQUEST_CODE = 5;
    public static final String NOTIFICATION_CHANNEL_ID = "TheSims1Mobile";
    public static final int NOTIFICATION_ID = 100;

    public final PreloaderDialog preloaderDialog = new PreloaderDialog(this);
    private SharedPreferences sharedPreferences;
    private WebView webView;
    private Intent notificationService;
    private final com.winlator.cmod.ui.MainNavigationCache navigationCache = new com.winlator.cmod.ui.MainNavigationCache();
    private boolean isInstallingCore = false;
    private int coreProgress = 0;

    public com.winlator.cmod.ui.MainNavigationCache getNavigationCache() { return navigationCache; }
    public boolean isDetailMode() { return false; }
    public void setDetailMode(boolean detail) {}
    public void setBottomNavigationVisible(boolean visible) {}
    public void setMainToolbarVisible(boolean visible) {}
    public void navigateToMainDestination(int menuItemId) {}
    public Fragment getVisibleMainFragment() { return null; }
    public int getPreviousMainDestination(int selected) { return selected; }
    public void applyImmersiveMode() { com.winlator.cmod.ui.theme.MenuImmersivePrefs.applyToActivity(this); }

    private static final Map<String, String> EXPANSION_NAMES = new LinkedHashMap<String, String>() {{
        put("ExpansionPack", "Livin' Large (Жизнь в кайф)");
        put("ExpansionPack2", "House Party (Вечеринка)");
        put("ExpansionPack3", "Hot Date (Свидание)");
        put("ExpansionPack4", "Vacation (Отпуск)");
        put("ExpansionPack5", "Unleashed (Питомцы)");
        put("ExpansionPack6", "Superstar (Суперзвезда)");
        put("ExpansionPack7", "Makin' Magic (Магия)");
    }};

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        sharedPreferences.edit().putBoolean("dark_mode", true).apply();
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        setTheme(R.style.AppTheme_Dark);

        super.onCreate(savedInstanceState);
        com.winlator.cmod.ui.UiStrings.install(this);
        com.winlator.cmod.ui.toast.ForegroundActivityTracker.install(getApplication());
        applyImmersiveMode();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#0B1618"));
            getWindow().setNavigationBarColor(Color.parseColor("#0B1618"));
        }

        notificationService = new Intent(this, NotificationService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)) {
            createNotificationChannel();
        }

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#0B1618"));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        webView.addJavascriptInterface(new Sims1Bridge(), "SimsBridge");
        setContentView(webView);

        webView.loadUrl("file:///android_asset/launcher.html");

        requestAppPermissions();
        checkAndPrepareEngine();
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(NOTIFICATION_CHANNEL_ID, "The Sims 1 Mobile", NotificationManager.IMPORTANCE_LOW);
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) manager.createNotificationChannel(channel);
    }

    private void requestAppPermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                        Manifest.permission.READ_EXTERNAL_STORAGE
                }, PERMISSION_WRITE_EXTERNAL_STORAGE_REQUEST_CODE);
            }
        } else if (!Environment.isExternalStorageManager()) {
            new AlertDialog.Builder(this)
                    .setTitle("Доступ к файлам игры")
                    .setMessage("Разрешите доступ ко всем файлам, чтобы лаунчер мог найти Sims.exe и запустить игру.")
                    .setPositiveButton("Открыть настройки", (d, w) -> {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                    })
                    .setNegativeButton("Позже", null)
                    .show();
        }
    }

    private void checkAndPrepareEngine() {
        ImageFs imageFs = ImageFs.find(this);
        boolean coreReady = imageFs.isValid() && imageFs.getVersion() >= ImageFsInstaller.LATEST_VERSION;
        if (!coreReady) {
            isInstallingCore = true;
            coreProgress = 5;
            notifyWebState();
            ImageFsInstaller.installFromAssetsSilently(this, new ImageFsInstaller.InstallationProgressListener() {
                @Override
                public void onProgress(int progress) {
                    coreProgress = progress;
                    notifyWebState();
                }

                @Override
                public void onFinished(boolean success) {
                    if (success) {
                        new Thread(() -> {
                            try {
                                if (!WineRuntimeGuard.isBundledMainInstalled(MainActivity.this)) {
                                    ImageFsInstaller.installWineFromAssets(null, MainActivity.this);
                                }
                                ensureSims1Container();
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                            isInstallingCore = false;
                            coreProgress = 100;
                            runOnUiThread(() -> {
                                sharedPreferences.edit().putBoolean(OnboardingActivity.PREF_ONBOARDING_COMPLETE, true).apply();
                                notifyWebState();
                            });
                        }).start();
                    } else {
                        isInstallingCore = false;
                        notifyWebState();
                    }
                }
            });
        } else {
            new Thread(() -> {
                ensureSims1Container();
                runOnUiThread(this::notifyWebState);
            }).start();
        }
    }

    private Container ensureSims1Container() {
        ContentsManager contentsManager = new ContentsManager(this);
        contentsManager.syncContents();
        ContainerManager manager = new ContainerManager(this);
        List<Container> containers = manager.getContainers();
        if (!containers.isEmpty()) {
            return containers.get(0);
        }
 String runtime = WineInfo.MAIN_WINE_VERSION.identifier();
        WineInfo wineInfo = WineInfo.fromIdentifier(this, contentsManager, runtime);
        final Container[] createdHolder = new Container[1];
        final Object lock = new Object();
        try {
            JSONObject data = new JSONObject();
            data.put("name", "TheSims1");
            data.put("screenSize", "800x600");
            data.put("envVars", Container.DEFAULT_ENV_VARS);
            data.put("graphicsDriver", Container.DEFAULT_GRAPHICS_DRIVER);
            data.put("graphicsDriverConfig", Container.DEFAULT_GRAPHICSDRIVERCONFIG);
            data.put("rendererNative", false);
            data.put("rendererPresentMode", "fifo");
            data.put("dxwrapper", Container.DEFAULT_DXWRAPPER);
            data.put("dxwrapperConfig", Container.DEFAULT_DXWRAPPERCONFIG);
            data.put("audioDriver", Container.DEFAULT_AUDIO_DRIVER);
            data.put("emulator", wineInfo.isArm64EC() ? "FEXCore" : "Box64");
            data.put("wincomponents", Container.DEFAULT_WINCOMPONENTS);
            data.put("drives", Container.DEFAULT_DRIVES);
            data.put("box64Version", wineInfo.isArm64EC() ? DefaultVersion.WOWBOX64 : DefaultVersion.BOX64);
            data.put("box64Preset", Box64Preset.PERFORMANCE);
            data.put("fexcoreVersion", DefaultVersion.FEXCORE);
            data.put("fexcorePreset", FEXCorePreset.INTERMEDIATE);
            data.put("wineVersion", runtime);
            OpenGLDriverDefaults.initialize(this, data);
            manager.createContainerAsync(data, contentsManager, created -> {
                synchronized (lock) {
                    createdHolder[0] = created;
                    lock.notifyAll();
                }
            });
            synchronized (lock) {
                if (createdHolder[0] == null) lock.wait(15000);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return createdHolder[0];
    }

    private File findSims1Exe() {
        String customExe = sharedPreferences.getString("sims1_exe_path", "");
        if (!customExe.isEmpty()) {
            File f = new File(customExe);
            if (f.isFile() && f.getName().equalsIgnoreCase("Sims.exe")) return f;
        }
        File ext = Environment.getExternalStorageDirectory();
        File[] candidates = new File[]{
                new File(ext, "Download/The Sims 1/Sims.exe"),
                new File(ext, "Download/The Sims/Sims.exe"),
                new File(ext, "Downloads/The Sims 1/Sims.exe"),
                new File(ext, "The Sims 1/Sims.exe"),
                new File(ext, "The Sims/Sims.exe"),
                new File(ext, "Games/The Sims 1/Sims.exe")
        };
        for (File exe : candidates) {
            if (exe.isFile()) return exe;
        }
        return null;
    }

    private File getSims1GameDir() {
        File exe = findSims1Exe();
        return exe != null ? exe.getParentFile() : null;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == OPEN_FILE_REQUEST_CODE && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String fileName = getFileNameFromUri(uri);
            if (fileName == null || !fileName.equalsIgnoreCase("Sims.exe")) {
                Toast.makeText(this, "Ошибка! Выберите именно файл Sims.exe", Toast.LENGTH_LONG).show();
                if (webView != null) {
                    webView.evaluateJavascript("if(window.onWrongFile) window.onWrongFile('" + (fileName != null ? fileName : "неизвестный файл") + "');", null);
                }
                return;
            }

            File resolvedFile = resolveFileFromUri(uri);
            if (resolvedFile != null && resolvedFile.isFile()) {
                sharedPreferences.edit().putString("sims1_exe_path", resolvedFile.getAbsolutePath()).apply();
                Toast.makeText(this, "Sims.exe найден! Создаём контейнер...", Toast.LENGTH_SHORT).show();
                new Thread(() -> {
                    ensureSims1Container();
                    runOnUiThread(this::notifyWebState);
                }).start();
            } else {
                Toast.makeText(this, "Не удалось получить путь. Выберите Sims.exe из памяти телефона (Download).", Toast.LENGTH_LONG).show();
            }
        }
    }

    private String getFileNameFromUri(Uri uri) {
        if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
            return new File(uri.getPath()).getName();
        }
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return cursor.getString(idx);
            }
        } catch (Exception ignored) {}
        String last = uri.getLastPathSegment();
        if (last != null && last.contains("/")) {
            return last.substring(last.lastIndexOf('/') + 1);
        }
        return last;
    }

    private File resolveFileFromUri(Uri uri) {
        if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
            return new File(uri.getPath());
        }
        try {
            if (DocumentsContract.isDocumentUri(this, uri)) {
                String docId = DocumentsContract.getDocumentId(uri);
                String[] split = docId.split(":");
                if (split.length >= 2 && "primary".equalsIgnoreCase(split[0])) {
                    return new File(Environment.getExternalStorageDirectory(), split[1]);
                }
            }
        } catch (Exception ignored) {}

        String path = uri.getPath();
        if (path != null) {
            int idx = path.indexOf("primary:");
            if (idx >= 0) {
                return new File(Environment.getExternalStorageDirectory(), path.substring(idx + 8));
            }
            File direct = new File(path);
            if (direct.isFile()) return direct;
        }
        return null;
    }

    private void notifyWebState() {
        if (webView != null) {
            runOnUiThread(() -> webView.evaluateJavascript("if(window.refreshApp) window.refreshApp();", null));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        notifyWebState();
    }

    public class Sims1Bridge {
        @JavascriptInterface
        public String getStateJson() {
            try {
                JSONObject obj = new JSONObject();
                obj.put("installing", isInstallingCore);
                obj.put("progress", coreProgress);

                File exeFile = findSims1Exe();
                File gameDir = exeFile != null ? exeFile.getParentFile() : null;
                obj.put("gameFound", exeFile != null);
                obj.put("gamePath", exeFile != null ? exeFile.getAbsolutePath() : "Не выбран (нажмите «Выбрать Sims.exe»)");

                int fpsLimit = sharedPreferences.getInt("sims1_fps_limit", 30);
                String renderer = sharedPreferences.getString("sims1_renderer", "DisplayX");
                obj.put("fpsLimit", fpsLimit);
                obj.put("renderer", renderer);

                StatFs stat = new StatFs(Environment.getExternalStorageDirectory().getPath());
                double freeGb = stat.getAvailableBytes() / (1024.0 * 1024.0 * 1024.0);
                obj.put("freeSpaceGb", String.format("%.1f ГБ", freeGb));

                JSONArray dlcs = new JSONArray();
                int activeDlcCount = 0;
                int downloadsCount = 0;
                int savesCount = 0;

                if (gameDir != null && gameDir.isDirectory()) {
                    for (Map.Entry<String, String> entry : EXPANSION_NAMES.entrySet()) {
                        String code = entry.getKey();
                        File packFolder = new File(gameDir, code);
                        if (packFolder.isDirectory()) {
                            activeDlcCount++;
                            JSONObject d = new JSONObject();
                            d.put("code", code);
                            d.put("name", entry.getValue());
                            d.put("enabled", true);
                            dlcs.put(d);
                        }
                    }
                    File dlDir = new File(gameDir, "Downloads");
                    if (dlDir.isDirectory()) downloadsCount = countFiles(dlDir);

                    for (int i = 1; i <= 8; i++) {
                        File userData = new File(gameDir, i == 1 ? "UserData" : "UserData" + i);
                        if (userData.isDirectory()) savesCount++;
                    }
                }

                obj.put("dlcs", dlcs);
                obj.put("activeDlcCount", activeDlcCount);
                obj.put("downloadsCount", downloadsCount);
                obj.put("savesCount", savesCount);
                return obj.toString();
            } catch (Exception e) {
                return "{\"error\":\"" + e.getMessage() + "\"}";
            }
        }

        @JavascriptInterface
        public void selectSimsExe() {
            runOnUiThread(() -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                startActivityForResult(Intent.createChooser(intent, "Выберите файл Sims.exe"), OPEN_FILE_REQUEST_CODE);
            });
        }

        @JavascriptInterface
        public void setGraphics(String renderer, int fpsLimit) {
            sharedPreferences.edit()
                    .putString("sims1_renderer", renderer)
                    .putInt("sims1_fps_limit", fpsLimit)
Используйте код с осторожностью.
.apply();
Container container = ensureSims1Container();
if (container != null) {
container.putExtra("useDisplayX", "DisplayX".equals(renderer) ? "1" : "0");
container.putExtra("nativeFpsLimit", String.valueOf(fpsLimit));
container.putExtra("nativeFpsLimiterEnabled", fpsLimit > 0 ? "1" : "0");
container.saveData();
}
runOnUiThread(() -> Toast.makeText(MainActivity.this, "Графика: " + renderer + " • " + (fpsLimit == 0 ? "Без лимита" : fpsLimit + " FPS"), Toast.LENGTH_SHORT).show());
}
@JavascriptInterface
public void backupSaves() {
File gameDir = getSims1GameDir();
if (gameDir == null) {
runOnUiThread(() -> Toast.makeText(MainActivity.this, "Сначала выберите Sims.exe!", Toast.LENGTH_SHORT).show());
return;
}
File backupDir = new File(Environment.getExternalStorageDirectory(), "Download/Sims1_Saves_Backup_" + System.currentTimeMillis());
for (int i = 1; i <= 8; i++) {
String folderName = (i == 1) ? "UserData" : "UserData" + i;
File src = new File(gameDir, folderName);
if (src.isDirectory()) {
copyFolder(src, new File(backupDir, folderName));
}
}
runOnUiThread(() -> Toast.makeText(MainActivity.this, "Сохранения (UserData) скопированы в Download!", Toast.LENGTH_LONG).show());
}
@JavascriptInterface
public void playGame() {
if (isInstallingCore) {
runOnUiThread(() -> Toast.makeText(MainActivity.this, "Подождите, идёт подготовка компонентов...", Toast.LENGTH_SHORT).show());
return;
}
File exeFile = findSims1Exe();
if (exeFile == null) {
runOnUiThread(() -> Toast.makeText(MainActivity.this, "Сначала нажмите «Выбрать Sims.exe»!", Toast.LENGTH_LONG).show());
return;
}
new Thread(() -> {
Container container = ensureSims1Container();
if (container == null) return;
String extRoot = Environment.getExternalStorageDirectory().getAbsolutePath();
String relPath = exeFile.getAbsolutePath().replace(extRoot, "");
String winPath = "D:" + relPath.replace('/', '\');
File desktopDir = container.getDesktopDir();
if (!desktopDir.exists()) desktopDir.mkdirs();
File shortcutFile = new File(desktopDir, "The Sims 1.desktop");
String desktopContent = "[Desktop Entry]\n"
+ "Name=The Sims 1\n"
+ "Exec=env WINEPREFIX='" + container.getRootDir().getAbsolutePath() + "/.wine' wine '" + winPath + "' -r800x600 -w\n"
+ "Type=Application\n"
+ "StartupNotify=true\n"
+ "container_id:" + container.id + "\n\n"
+ "[Extra Data]\n"
+ "simTouchScreen=1\n"
+ "hideCursor=0\n"
+ "fullscreenStretched=1\n";
try (FileOutputStream fos = new FileOutputStream(shortcutFile)) {
fos.write(desktopContent.getBytes(StandardCharsets.UTF_8));
} catch (IOException e) {
e.printStackTrace();
}
runOnUiThread(() -> {
Intent intent = new Intent(MainActivity.this, XServerDisplayActivity.class);
intent.putExtra("container_id", container.id);
intent.putExtra("shortcut_path", shortcutFile.getAbsolutePath());
intent.putExtra("shortcut_name", "The Sims 1");
startActivity(intent);
});
}).start();
}
}
private int countFiles(File dir) {
if (dir == null || !dir.isDirectory()) return 0;
int count = 0;
File[] files = dir.listFiles();
if (files != null) {
for (File f : files) {
if (f.isFile()) count++;
else if (f.isDirectory()) count += countFiles(f);
}
}
return count;
}
private void copyFolder(File src, File dest) {
if (!src.exists()) return;
if (src.isDirectory()) {
if (!dest.exists()) dest.mkdirs();
String[] children = src.list();
if (children != null) {
for (String child : children) {
copyFolder(new File(src, child), new File(dest, child));
}
}
} else {
try (FileInputStream in = new FileInputStream(src);
FileOutputStream out = new FileOutputStream(dest)) {
byte[] buf = new byte[8192];
int len;
while ((len = in.read(buf)) > 0) {
out.write(buf, 0, len);
}
} catch (IOException e) {
e.printStackTrace();
}
}
}
}
