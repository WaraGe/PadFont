// SPDX-License-Identifier: GPL-3.0-only
// PadFont — minimal, dependency-free ContentProvider that exposes only the downloaded update APK
// under cache/updates/*.apk to the system package installer through a temporary read grant.
package dev.warage.padfont;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;

/**
 * Replaces a FileProvider library: the installer receives
 * {@code content://dev.warage.padfont.updates/<name>.apk} with
 * {@code FLAG_GRANT_READ_URI_PERMISSION} and this provider opens only regular {@code .apk} files
 * inside {@code cache/updates}. The provider is not exported and supports read-only access.
 */
public final class UpdateFileProvider extends ContentProvider {
  public static final String AUTHORITY = "dev.warage.padfont.updates";
  public static final String MIME_APK = "application/vnd.android.package-archive";
  private static final String DIR = "updates";

  /** Content URI for a downloaded APK file name inside cache/updates. */
  public static Uri uriFor(String apkName) {
    return Uri.parse("content://" + AUTHORITY + "/" + apkName);
  }

  @Override
  public boolean onCreate() {
    return true;
  }

  @Override
  public Cursor query(
      Uri uri,
      String[] projection,
      String selection,
      String[] selectionArgs,
      String sortOrder) {
    return null;
  }

  @Override
  public String getType(Uri uri) {
    return MIME_APK;
  }

  @Override
  public Uri insert(Uri uri, ContentValues values) {
    throw new UnsupportedOperationException("read-only provider");
  }

  @Override
  public int delete(Uri uri, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("read-only provider");
  }

  @Override
  public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("read-only provider");
  }

  @Override
  public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
    if (uri == null || mode == null || !"r".equals(mode.trim())) {
      throw new FileNotFoundException("read-only provider");
    }
    String name = uri.getLastPathSegment();
    if (!safeApkName(name)) throw new FileNotFoundException("invalid update file name");
    Context c = getContext();
    if (c == null) throw new FileNotFoundException("no context");
    File dir = new File(c.getCacheDir(), DIR);
    File file = new File(dir, name);
    try {
      String dirPath = dir.getCanonicalPath() + File.separator;
      String path = file.getCanonicalPath();
      if (!path.startsWith(dirPath)) throw new FileNotFoundException("outside updates folder");
    } catch (java.io.IOException e) {
      throw new FileNotFoundException("path check failed");
    }
    if (!file.isFile()) throw new FileNotFoundException("update file missing");
    return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
  }

  /** Only plain {@code *.apk} names: letters, digits, dot, underscore, hyphen, no path parts. */
  static boolean safeApkName(String name) {
    if (name == null || name.isEmpty() || name.length() > 96) return false;
    if (name.contains("/") || name.contains("\\") || name.contains("..")) return false;
    if (!name.endsWith(".apk")) return false;
    for (int i = 0; i < name.length(); i++) {
      char ch = name.charAt(i);
      boolean ok =
          (ch >= 'a' && ch <= 'z')
              || (ch >= 'A' && ch <= 'Z')
              || (ch >= '0' && ch <= '9')
              || ch == '.'
              || ch == '_'
              || ch == '-';
      if (!ok) return false;
    }
    return true;
  }
}
