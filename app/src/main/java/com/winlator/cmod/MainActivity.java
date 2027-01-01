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
