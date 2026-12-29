package id.chatku;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.*;
import android.widget.Toast;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final String HOST = "chatku-three.vercel.app";
    private ValueCallback<Uri[]> picker;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        WebView web = new WebView(this);
        setContentView(web);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(this, "Android");
        web.setWebViewClient(new WebViewClient() {
            // hanya situs sendiri yang dibuka di dalam app (bridge Android ikut terbuka ke halaman)
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (HOST.equals(r.getUrl().getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception ignored) { }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (picker != null) picker.onReceiveValue(null);
                picker = callback;
                Intent i = params.createIntent().putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                try { startActivityForResult(i, 1); } catch (Exception e) { picker = null; return false; }
                return true;
            }
        });
        web.loadUrl("https://" + HOST);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (picker == null) return;
        Uri[] uris = null;
        if (result == RESULT_OK && data != null && data.getClipData() != null) {
            uris = new Uri[data.getClipData().getItemCount()];
            for (int i = 0; i < uris.length; i++) uris[i] = data.getClipData().getItemAt(i).getUri();
        } else {
            uris = WebChromeClient.FileChooserParams.parseResult(result, data);
        }
        picker.onReceiveValue(uris);
        picker = null;
    }

    @JavascriptInterface
    public void save(String name, String text) {
        String message = "Tersimpan di Download: " + name;
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Downloads.DISPLAY_NAME, name);
            v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                out.write(text.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            message = "Gagal menyimpan " + name;
        }
        String shown = message;
        runOnUiThread(() -> Toast.makeText(this, shown, Toast.LENGTH_LONG).show());
    }
}
