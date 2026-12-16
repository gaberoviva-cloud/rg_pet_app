package br.com.gaberoviva.rgpet;

import android.Manifest;
import android.content.ContentValues;
import android.content.Context;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;

import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * Salva arquivos nos lugares públicos certos via MediaStore:
 * imagens na galeria (Pictures/RG Pet) e documentos em Downloads.
 * Android 10+ (API 29+) não exige permissão para mídia própria;
 * em Android antigo pede WRITE_EXTERNAL_STORAGE (até API 32).
 */
@CapacitorPlugin(
        name = "SalvarMidia",
        permissions = {
                @Permission(alias = "armazenamento", strings = { Manifest.permission.WRITE_EXTERNAL_STORAGE })
        }
)
public class SalvarMidiaPlugin extends Plugin {

    @PluginMethod
    public void salvarImagem(PluginCall call) {
        salvar(call, true);
    }

    @PluginMethod
    public void salvarDownload(PluginCall call) {
        salvar(call, false);
    }

    private void salvar(PluginCall call, boolean imagem) {
        call.getData().put("destinoImagem", imagem);
        if (Build.VERSION.SDK_INT <= 32
                && getPermissionState("armazenamento") != PermissionState.GRANTED) {
            requestPermissionForAlias("armazenamento", call, "aposPermissaoSalvar");
            return;
        }
        executarSalvar(call, imagem);
    }

    @PermissionCallback
    private void aposPermissaoSalvar(PluginCall call) {
        if (getPermissionState("armazenamento") != PermissionState.GRANTED) {
            call.reject("Permissão de armazenamento negada.");
            return;
        }
        executarSalvar(call, call.getData().optBoolean("destinoImagem", false));
    }

    private void executarSalvar(PluginCall call, boolean imagem) {
        try {
            String nome = nomeSeguro(call.getString("nome", imagem ? "RG_Pet.png" : "arquivo"));
            String base64 = call.getString("base64", "");
            if (base64 == null || base64.isEmpty()) {
                call.reject("Arquivo vazio.");
                return;
            }
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            String mime = call.getString("mime", imagem ? "image/png" : "application/octet-stream");
            Context context = getContext();
            Uri uri;
            String caminho;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                uri = salvarMediaStore(context, nome, mime, bytes, imagem);
                caminho = imagem ? "Galeria · Pictures/RG Pet/" + nome : "Downloads/" + nome;
            } else {
                File arquivo = salvarLegado(context, nome, bytes, imagem);
                uri = Uri.fromFile(arquivo);
                caminho = imagem ? "Galeria · Pictures/RG Pet/" + nome : "Downloads/" + nome;
                MediaScannerConnection.scanFile(context,
                        new String[] { arquivo.getAbsolutePath() },
                        new String[] { mime }, null);
            }
            JSObject resultado = new JSObject();
            resultado.put("uri", uri.toString());
            resultado.put("caminho", caminho);
            call.resolve(resultado);
        } catch (Exception e) {
            call.reject("Não foi possível salvar: " + e.getMessage());
        }
    }

    private Uri salvarMediaStore(Context context, String nome, String mime, byte[] bytes, boolean imagem)
            throws Exception {
        ContentValues valores = new ContentValues();
        valores.put(MediaStore.MediaColumns.DISPLAY_NAME, nome);
        valores.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        Uri colecao;
        if (imagem) {
            valores.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/RG Pet");
            colecao = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        } else {
            valores.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            colecao = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
        }
        valores.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri uri = context.getContentResolver().insert(colecao, valores);
        if (uri == null) throw new Exception("MediaStore recusou o arquivo.");
        try {
            OutputStream saida = context.getContentResolver().openOutputStream(uri);
            if (saida == null) throw new Exception("Não foi possível abrir o arquivo.");
            saida.write(bytes);
            saida.close();
            valores.clear();
            valores.put(MediaStore.MediaColumns.IS_PENDING, 0);
            context.getContentResolver().update(uri, valores, null, null);
            return uri;
        } catch (Exception e) {
            context.getContentResolver().delete(uri, null, null);
            throw e;
        }
    }

    private File salvarLegado(Context context, String nome, byte[] bytes, boolean imagem)
            throws Exception {
        File pasta;
        if (imagem) {
            pasta = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_PICTURES), "RG Pet");
        } else {
            pasta = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS);
        }
        if (!pasta.exists() && !pasta.mkdirs()) throw new Exception("Pasta de destino indisponível.");
        File arquivo = new File(pasta, nome);
        FileOutputStream saida = new FileOutputStream(arquivo);
        saida.write(bytes);
        saida.close();
        return arquivo;
    }

    private String nomeSeguro(String nome) {
        String limpo = nome == null ? "" : nome.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        return limpo.isEmpty() ? "RG_Pet" : limpo;
    }
}
