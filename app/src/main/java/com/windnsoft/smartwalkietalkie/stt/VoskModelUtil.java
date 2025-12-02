package com.windnsoft.smartwalkietalkie.stt;

import android.content.Context;
import android.content.res.AssetManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

// VoskModelUtil.java
public class VoskModelUtil {

    public static String copyAssetsModelIfNeeded(Context context, String assetDirName) throws IOException {
        File modelsDir = new File(context.getFilesDir(), assetDirName);
        if (!modelsDir.exists()) {
            copyAssets(context, assetDirName, modelsDir.getAbsolutePath());
        }
        return modelsDir.getAbsolutePath();
    }

    private static void copyAssets(Context context, String assetDirName, String outPath) throws IOException {
        AssetManager assetManager = context.getAssets();
        String[] files = assetManager.list(assetDirName);
        if (files == null || files.length == 0) {
            // 폴더가 아니라 파일일 수도 있으니 재귀
            copyFile(context, assetDirName, outPath);
            return;
        }

        File outDir = new File(outPath);
        if (!outDir.exists()) outDir.mkdirs();

        for (String file : files) {
            String inAssetPath = assetDirName + "/" + file;
            String outFilePath = outPath + "/" + file;
            String[] subFiles = assetManager.list(inAssetPath);
            if (subFiles != null && subFiles.length > 0) {
                // 디렉토리
                copyAssets(context, inAssetPath, outFilePath);
            } else {
                // 파일
                copyFile(context, inAssetPath, outFilePath);
            }
        }
    }

    private static void copyFile(Context context, String assetPath, String outFilePath) throws IOException {
        InputStream in = context.getAssets().open(assetPath);
        File outFile = new File(outFilePath);
        outFile.getParentFile().mkdirs();

        OutputStream out = new FileOutputStream(outFile);
        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        in.close();
        out.flush();
        out.close();
    }
}
