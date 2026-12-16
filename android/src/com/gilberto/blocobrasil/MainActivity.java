package com.gilberto.blocobrasil;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.ArrayList;
import java.util.List;

/**
 * BLOCO BRASIL — Mundo Aberto Brasileiro, por IIBERTOX.
 * O jogo roda numa WebView em paisagem, tela cheia, carregado de assets/index.html.
 * Microfone/camera sao concedidos ao jogo para a voz por aproximacao e ligacoes.
 */
public class MainActivity extends Activity {

    private static final int REQ_PERMISSOES = 42;

    private WebView web;
    private PermissionRequest pedidoPendente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Tela ligada enquanto joga
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setContentView(web);
        telaCheia();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUserAgentString(s.getUserAgentString() + " BlocoBrasilApp/1.0");

        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> tratarPedido(request));
            }

            @Override
            public void onPermissionRequestCanceled(PermissionRequest request) {
                if (pedidoPendente == request) pedidoPendente = null;
            }
        });

        if (savedInstanceState == null) {
            web.loadUrl("file:///android_asset/index.html");
        } else {
            web.restoreState(savedInstanceState);
        }
    }

    /** Concede mic/camera ao jogo; se faltar permissao do Android, pede em portugues. */
    private void tratarPedido(PermissionRequest request) {
        List<String> faltando = new ArrayList<>();
        for (String recurso : request.getResources()) {
            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(recurso)
                    && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                            != PackageManager.PERMISSION_GRANTED) {
                faltando.add(Manifest.permission.RECORD_AUDIO);
            }
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(recurso)
                    && checkSelfPermission(Manifest.permission.CAMERA)
                            != PackageManager.PERMISSION_GRANTED) {
                faltando.add(Manifest.permission.CAMERA);
            }
        }
        if (faltando.isEmpty()) {
            request.grant(request.getResources());
            return;
        }
        pedidoPendente = request;
        boolean querMic = faltando.contains(Manifest.permission.RECORD_AUDIO);
        String texto = querMic
                ? "O BLOCO BRASIL precisa do microfone para o chat de voz de "
                        + "aproximacao e as ligacoes com outros jogadores. "
                        + "Sem ele, voce joga normalmente, mas ninguem te ouve."
                : "O BLOCO BRASIL precisa da camera para a ligacao por camera "
                        + "com outros jogadores.";
        new AlertDialog.Builder(this)
                .setTitle("Permissao do jogo")
                .setMessage(texto)
                .setPositiveButton("Permitir", (d, w) ->
                        requestPermissions(faltando.toArray(new String[0]), REQ_PERMISSOES))
                .setNegativeButton("Agora nao", (d, w) -> {
                    if (pedidoPendente != null) {
                        pedidoPendente.deny();
                        pedidoPendente = null;
                    }
                })
                .setOnCancelListener(d -> {
                    if (pedidoPendente != null) {
                        pedidoPendente.deny();
                        pedidoPendente = null;
                    }
                })
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int codigo, String[] permissoes, int[] resultados) {
        super.onRequestPermissionsResult(codigo, permissoes, resultados);
        if (codigo != REQ_PERMISSOES || pedidoPendente == null) return;
        List<String> conceder = new ArrayList<>();
        for (String recurso : pedidoPendente.getResources()) {
            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(recurso)
                    && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                            == PackageManager.PERMISSION_GRANTED) {
                conceder.add(recurso);
            }
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(recurso)
                    && checkSelfPermission(Manifest.permission.CAMERA)
                            == PackageManager.PERMISSION_GRANTED) {
                conceder.add(recurso);
            }
        }
        if (conceder.isEmpty()) {
            pedidoPendente.deny();
        } else {
            pedidoPendente.grant(conceder.toArray(new String[0]));
        }
        pedidoPendente = null;
    }

    private void telaCheia() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) telaCheia();
    }

    @Override
    public void onBackPressed() {
        // Voltar navega dentro do jogo; so fecha se nao houver para onde voltar
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (web != null) web.saveState(outState);
    }

    @Override
    protected void onPause() {
        if (web != null) web.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
        telaCheia();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
