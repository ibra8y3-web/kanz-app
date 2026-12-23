package store.almasdar;

/* loaded from: classes.dex */
public class Dl extends android.content.BroadcastReceiver {
    static final java.lang.String COUNTER = "https://kanz-counter.ly5301679.workers.dev";
    static final android.os.Handler H = new android.os.Handler(android.os.Looper.getMainLooper());
    static store.almasdar.MainActivity live;

    @Override // android.content.BroadcastReceiver
    public void onReceive(android.content.Context context, android.content.Intent intent) {
        if ("android.intent.action.DOWNLOAD_COMPLETE".equals(intent.getAction())) {
            long longExtra = intent.getLongExtra("extra_download_id", -1L);
            if (longExtra >= 0) {
                handle(context.getApplicationContext(), longExtra);
            }
        }
    }

    
    public static synchronized long start(android.content.Context context, org.json.JSONObject jSONObject) throws java.lang.Exception {
        long enqueue;
        synchronized (store.almasdar.Dl.class) {
            android.content.SharedPreferences sharedPreferences = context.getSharedPreferences("s", 0);
            android.app.DownloadManager downloadManager = (android.app.DownloadManager) context.getSystemService("download");
            java.io.File file = new java.io.File(jSONObject.getString("file"));
            file.getParentFile().mkdirs();
            if (file.exists()) {
                file.delete();
            }
            android.app.DownloadManager.Request request = new android.app.DownloadManager.Request(android.net.Uri.parse(jSONObject.getJSONArray("urls").getString(jSONObject.optInt("ui"))));
            request.setDestinationUri(android.net.Uri.fromFile(file));
            request.setTitle(jSONObject.optString("name"));
            request.setNotificationVisibility(0);
            if (jSONObject.optBoolean("wifi")) {
                request.setAllowedNetworkTypes(2);
            }
            request.addRequestHeader("User-Agent", "Kanz-Store");
            enqueue = downloadManager.enqueue(request);
            org.json.JSONObject jSONObject2 = new org.json.JSONObject(sharedPreferences.getString("dmq", "{}"));
            jSONObject2.put(java.lang.String.valueOf(enqueue), jSONObject);
            sharedPreferences.edit().putString("dmq", jSONObject2.toString()).commit();
            watch(context, enqueue, jSONObject);
        }
        return enqueue;
    }

    static void watch(final android.content.Context context, final long j, final org.json.JSONObject jSONObject) {
        try {
            org.json.JSONArray jSONArray = jSONObject.getJSONArray("urls");
            final int optInt = jSONObject.optInt("ui") + 1;
            if (optInt < jSONArray.length() && !jSONObject.optBoolean("wt")) {
                new java.lang.Thread(new java.lang.Runnable() { // from class: store.almasdar.Dl$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        store.almasdar.Dl.lambda$watch$0(context, j, jSONObject, optInt);
                    }
                }).start();
            }
        } catch (java.lang.Exception e) {
        }
    }

    
    public static /* synthetic */ void lambda$watch$0(android.content.Context context, long j, org.json.JSONObject jSONObject, int i) {
        try {
            java.lang.Thread.sleep(25000L);
            android.app.DownloadManager downloadManager = (android.app.DownloadManager) context.getSystemService("download");
            android.database.Cursor query = downloadManager.query(new android.app.DownloadManager.Query().setFilterById(j));
            int i2 = -1;
            long j2 = 0;
            if (query != null) {
                if (query.moveToFirst()) {
                    i2 = query.getInt(query.getColumnIndex("status"));
                    j2 = query.getLong(query.getColumnIndex("bytes_so_far"));
                }
                query.close();
            }
            if ((i2 == 2 || i2 == 1) && j2 < 819200) {
                android.content.SharedPreferences sharedPreferences = context.getSharedPreferences("s", 0);
                try {
                    org.json.JSONObject jSONObject2 = new org.json.JSONObject(sharedPreferences.getString("dmq", "{}"));
                    jSONObject2.remove(java.lang.String.valueOf(j));
                    sharedPreferences.edit().putString("dmq", jSONObject2.toString()).commit();
                } catch (java.lang.Exception e) {
                }
                downloadManager.remove(j);
                jSONObject.put("ui", i);
                jSONObject.put("wt", 1);
                start(context, jSONObject);
            }
        } catch (java.lang.Throwable th) {
        }
    }

    
    public static boolean queued(android.content.Context context, java.lang.String str) {
        try {
            org.json.JSONObject jSONObject = new org.json.JSONObject(context.getSharedPreferences("s", 0).getString("dmq", "{}"));
            java.util.Iterator<java.lang.String> keys = jSONObject.keys();
            while (keys.hasNext()) {
                if (str.equals(jSONObject.getJSONObject(keys.next()).optString("key"))) {
                    return true;
                }
            }
        } catch (java.lang.Exception e) {
        }
        return false;
    }

    
    public static void handle(final android.content.Context context, final long j) {
        android.content.SharedPreferences sharedPreferences = context.getSharedPreferences("s", 0);
        try {
            org.json.JSONObject jSONObject = new org.json.JSONObject(sharedPreferences.getString("dmq", "{}"));
            final org.json.JSONObject optJSONObject = jSONObject.optJSONObject(java.lang.String.valueOf(j));
            if (optJSONObject == null) {
                return;
            }
            jSONObject.remove(java.lang.String.valueOf(j));
            sharedPreferences.edit().putString("dmq", jSONObject.toString()).commit();
            new java.lang.Thread(new java.lang.Runnable() { // from class: store.almasdar.Dl$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    store.almasdar.Dl.lambda$handle$2(context, j, optJSONObject);
                }
            }).start();
        } catch (java.lang.Exception e) {
        }
    }

    
    public static /* synthetic */ void lambda$handle$2(final android.content.Context context, long j, final org.json.JSONObject jSONObject) {
        java.io.File file0 = null;
        java.lang.String str0 = null;
        java.lang.String valueOf0 = null;
        int i;
        int i2;
        java.lang.String str2;
        java.io.File file2;
        java.lang.String str3 = null;
        try {
            android.database.Cursor query = ((android.app.DownloadManager) context.getSystemService("download")).query(new android.app.DownloadManager.Query().setFilterById(j));
            if (query != null) {
                if (query.moveToFirst()) {
                    i = query.getInt(query.getColumnIndex("status"));
                    i2 = query.getInt(query.getColumnIndex("reason"));
                } else {
                    i = -1;
                    i2 = 0;
                }
                query.close();
            } else {
                i = -1;
                i2 = 0;
            }
            if (i == 8) {
                file2 = new java.io.File(jSONObject.getString("file"));
                java.lang.String optString = jSONObject.optString("sha");
                if (!optString.isEmpty() && !sha(file2).equalsIgnoreCase(optString)) {
                    file2.delete();
                    throw new java.io.IOException("البصمة غير مطابقة، تم حذف الملف");
                }
                android.content.pm.PackageInfo packageArchiveInfo = context.getPackageManager().getPackageArchiveInfo(file2.getPath(), 0);
                if (packageArchiveInfo == null) {
                    file2.delete();
                    throw new java.io.IOException("الملف مش APK سليم");
                }
                str2 = packageArchiveInfo.packageName;
            } else if (i == -1) {
                str2 = null;
                str3 = "اتلغى التحميل";
                file2 = null;
            } else {
                int optInt = jSONObject.optInt("ui") + 1;
                if (optInt < jSONObject.getJSONArray("urls").length()) {
                    jSONObject.put("ui", optInt);
                    start(context, jSONObject);
                    return;
                } else {
                    str2 = null;
                    str3 = "فشل التحميل (" + i2 + ")";
                    file2 = null;
                }
            }
            file0 = file2;
            str0 = str2;
            valueOf0 = str3;
        } catch (java.lang.Exception e) {
            valueOf0 = java.lang.String.valueOf(e.getMessage());
            file0 = null;
            str0 = null;
        }
        final java.io.File file = file0;
        final java.lang.String str = str0;
        final java.lang.String valueOf = valueOf0;
        H.post(new java.lang.Runnable() { // from class: store.almasdar.Dl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                store.almasdar.Dl.done(context, jSONObject, file, str, valueOf);
            }
        });
    }

    static java.lang.String sha(java.io.File file) throws java.lang.Exception {
        int i;
        java.security.MessageDigest messageDigest = java.security.MessageDigest.getInstance("SHA-256");
        java.io.FileInputStream fileInputStream = new java.io.FileInputStream(file);
        byte[] bArr = new byte[65536];
        while (true) {
            int read = fileInputStream.read(bArr);
            if (read <= 0) {
                break;
            }
            messageDigest.update(bArr, 0, read);
        }
        fileInputStream.close();
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        for (byte b : messageDigest.digest()) {
            sb.append(java.lang.String.format("%02x", java.lang.Byte.valueOf(b)));
        }
        return sb.toString();
    }

    
    public static void done(android.content.Context context, org.json.JSONObject jSONObject, java.io.File file, java.lang.String str, java.lang.String str2) {
        store.almasdar.MainActivity mainActivity = live;
        java.lang.String optString = jSONObject.optString("key");
        java.lang.String optString2 = jSONObject.optString("name");
        if (mainActivity != null) {
            mainActivity.onDlDone(jSONObject, file, str, str2);
        } else {
            headlessRec(context, jSONObject, file, str, str2);
        }
        store.almasdar.MainActivity.ensureLang(context);
        if (str2 != null) {
            if (mainActivity == null || !mainActivity.resumed) {
                notifyUser(context, optString.hashCode(), store.almasdar.MainActivity.tr("فشل تنزيل ") + optString2, store.almasdar.MainActivity.tr(str2), null);
                return;
            }
            return;
        }
        if (jSONObject.optBoolean("auto")) {
            if (newPerms(context, file, str).isEmpty()) {
                try {
                    install(context, file, true);
                    notifyUser(context, optString.hashCode(), store.almasdar.MainActivity.tr("جاري تحديث ") + optString2, store.almasdar.MainActivity.tr("تحديث تلقائي على الواي فاي"), null);
                    return;
                } catch (java.lang.Exception e) {
                }
            } else {
                notifyUser(context, optString.hashCode(), optString2 + " " + store.almasdar.MainActivity.tr("جاهز للتحديث"), store.almasdar.MainActivity.tr("فيه أذونات جديدة، اضغط للمراجعة قبل التثبيت"), reviewIntent(context, optString));
                return;
            }
        }
        if (mainActivity == null || !mainActivity.resumed) {
            notifyUser(context, optString.hashCode(), optString2 + " " + store.almasdar.MainActivity.tr("جاهز للتثبيت"), store.almasdar.MainActivity.tr("اضغط للمراجعة والتثبيت"), reviewIntent(context, optString));
        } else {
            mainActivity.review(optString);
        }
    }

    static android.app.PendingIntent reviewIntent(android.content.Context context, java.lang.String str) {
        return android.app.PendingIntent.getActivity(context, str.hashCode(), new android.content.Intent(context, (java.lang.Class<?>) store.almasdar.MainActivity.class).putExtra("review", str).addFlags(805306368), 201326592);
    }

    static void headlessRec(android.content.Context context, org.json.JSONObject jSONObject, java.io.File file, java.lang.String str, java.lang.String str2) {
        try {
            android.content.SharedPreferences sharedPreferences = context.getSharedPreferences("s", 0);
            java.lang.String optString = jSONObject.optString("key");
            org.json.JSONArray jSONArray = new org.json.JSONArray(sharedPreferences.getString("recs", "[]"));
            org.json.JSONObject jSONObject2 = null;
            for (int i = 0; i < jSONArray.length(); i++) {
                if (optString.equals(jSONArray.getJSONObject(i).optString("key"))) {
                    jSONObject2 = jSONArray.getJSONObject(i);
                }
            }
            if (jSONObject2 == null) {
                jSONObject2 = new org.json.JSONObject();
                jSONObject2.put("key", optString);
                jSONObject2.put("name", jSONObject.optString("name"));
                jSONObject2.put("sub", "");
                jSONObject2.put("gh", jSONObject.optBoolean("gh"));
                jSONArray.put(jSONObject2);
            }
            jSONObject2.put("ts", java.lang.System.currentTimeMillis());
            if (str2 != null) {
                jSONObject2.put("state", 4);
            } else {
                jSONObject2.put("state", 2);
                jSONObject2.put("file", file.getPath());
                jSONObject2.put("pkg", str);
                if (jSONObject.optString("tag").length() > 0) {
                    sharedPreferences.edit().putString("ghv:" + optString, jSONObject.optString("tag")).apply();
                }
            }
            sharedPreferences.edit().putString("recs", jSONArray.toString()).apply();
        } catch (java.lang.Exception e) {
        }
    }

    
    public static java.util.List<java.lang.String> newPerms(android.content.Context context, java.io.File file, java.lang.String str) {
        android.content.pm.PackageManager packageManager = null;
        android.content.pm.PackageInfo packageArchiveInfo = null;
        java.util.ArrayList arrayList = new java.util.ArrayList();
        try {
            packageManager = context.getPackageManager();
            packageArchiveInfo = packageManager.getPackageArchiveInfo(file.getPath(), 4096);
        } catch (java.lang.Exception e) {
        }
        if (packageArchiveInfo != null && packageArchiveInfo.requestedPermissions != null) {
            java.util.HashSet hashSet = new java.util.HashSet();
            try {
                android.content.pm.PackageInfo packageInfo = packageManager.getPackageInfo(str, 4096);
                if (packageInfo.requestedPermissions != null) {
                    hashSet.addAll(java.util.Arrays.asList(packageInfo.requestedPermissions));
                }
                for (java.lang.String str2 : packageArchiveInfo.requestedPermissions) {
                    if (!hashSet.contains(str2) && store.almasdar.MainActivity.permLabel(str2) != null && store.almasdar.MainActivity.permRisky(str2)) {
                        arrayList.add(str2);
                    }
                }
                return arrayList;
            } catch (java.lang.Exception e2) {
                return arrayList;
            }
        }
        return arrayList;
    }

    
    public static void install(android.content.Context context, java.io.File file, boolean z) throws java.lang.Exception {
        android.content.pm.PackageInstaller packageInstaller = context.getPackageManager().getPackageInstaller();
        android.content.pm.PackageInstaller.SessionParams sessionParams = new android.content.pm.PackageInstaller.SessionParams(1);
        if (android.os.Build.VERSION.SDK_INT >= 31 && z) {
            sessionParams.setRequireUserAction(2);
        }
        int createSession = packageInstaller.createSession(sessionParams);
        android.content.pm.PackageInstaller.Session openSession = packageInstaller.openSession(createSession);
        java.io.OutputStream openWrite = openSession.openWrite("app", 0L, file.length());
        java.io.FileInputStream fileInputStream = new java.io.FileInputStream(file);
        byte[] bArr = new byte[65536];
        while (true) {
            int read = fileInputStream.read(bArr);
            if (read <= 0) {
                break;
            } else {
                openWrite.write(bArr, 0, read);
            }
        }
        openSession.fsync(openWrite);
        openWrite.close();
        fileInputStream.close();
        openSession.commit(android.app.PendingIntent.getBroadcast(context, createSession, new android.content.Intent(context, (java.lang.Class<?>) store.almasdar.InstallReceiver.class), 134217728 | (android.os.Build.VERSION.SDK_INT >= 31 ? 33554432 : 0)).getIntentSender());
    }

    
    public static void notifyUser(android.content.Context context, int i, java.lang.String str, java.lang.String str2, android.app.PendingIntent pendingIntent) {
        try {
            android.app.NotificationManager notificationManager = (android.app.NotificationManager) context.getSystemService("notification");
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                notificationManager.createNotificationChannel(new android.app.NotificationChannel("kanz", "Kanz", 3));
            }
            android.app.Notification.Builder builder = android.os.Build.VERSION.SDK_INT >= 26 ? new android.app.Notification.Builder(context, "kanz") : new android.app.Notification.Builder(context);
            builder.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(str).setContentText(str2).setAutoCancel(true);
            if (pendingIntent != null) {
                builder.setContentIntent(pendingIntent);
            }
            notificationManager.notify(i, builder.build());
        } catch (java.lang.Exception e) {
        }
    }
}
