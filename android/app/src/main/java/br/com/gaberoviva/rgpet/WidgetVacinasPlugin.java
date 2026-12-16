package br.com.gaberoviva.rgpet;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Base64;

import java.io.File;
import java.io.FileOutputStream;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.PluginMethod;

/**
 * Ponte JS -> nativo do widget de vacinas.
 * atualizar(): grava o estado calculado no JS e força o refresh.
 * solicitarFixar(): pede ao launcher para fixar o widget (API 26+).
 */
@CapacitorPlugin(name = "WidgetVacinas")
public class WidgetVacinasPlugin extends Plugin {

    @PluginMethod
    public void atualizar(PluginCall call) {
        JSObject dados = call.getData();
        Context context = getContext();
        SharedPreferences.Editor editor =
                context.getSharedPreferences(VacinasWidgetProvider.PREFS, Context.MODE_PRIVATE).edit();
        editor.putString(VacinasWidgetProvider.KEY_PET_NOME, dados.optString("petNome", ""));
        editor.putString(VacinasWidgetProvider.KEY_ESTADO, dados.optString("estado", "sem-pet"));
        editor.putString(VacinasWidgetProvider.KEY_VACINA_NOME, dados.optString("vacinaNome", ""));
        editor.putString(VacinasWidgetProvider.KEY_TITULO, dados.optString("titulo", "RG do Pet"));
        editor.putString(VacinasWidgetProvider.KEY_DETALHE, dados.optString("detalhe", ""));
        editor.putLong(VacinasWidgetProvider.KEY_PROXIMA_EPOCH, dados.optLong("proximaEpoch", 0L));
        // Foto miniatura em arquivo interno (não incha SharedPreferences).
        // Vazia = pet sem foto: apaga o arquivo para o widget voltar à patinha.
        String fotoBase64 = dados.optString("fotoBase64", "");
        File fotoArquivo = new File(context.getFilesDir(), VacinasWidgetProvider.FOTO_NOME);
        try {
            if (fotoBase64 != null && !fotoBase64.isEmpty()) {
                byte[] bytes = Base64.decode(fotoBase64, Base64.DEFAULT);
                FileOutputStream saida = new FileOutputStream(fotoArquivo);
                saida.write(bytes);
                saida.close();
                editor.putString(VacinasWidgetProvider.KEY_FOTO_ARQUIVO, VacinasWidgetProvider.FOTO_NOME);
            } else {
                if (fotoArquivo.exists()) fotoArquivo.delete();
                editor.putString(VacinasWidgetProvider.KEY_FOTO_ARQUIVO, "");
            }
        } catch (Exception e) {
            editor.putString(VacinasWidgetProvider.KEY_FOTO_ARQUIVO, "");
        }
        editor.apply();
        VacinasWidgetProvider.atualizarTodos(context);
        call.resolve();
    }

    @PluginMethod
    public void solicitarFixar(PluginCall call) {
        JSObject resultado = new JSObject();
        Context context = getContext();
        boolean suportado = false;
        boolean solicitado = false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            suportado = manager.isRequestPinAppWidgetSupported();
            if (suportado) {
                ComponentName provider = new ComponentName(context, VacinasWidgetProvider.class);
                solicitado = manager.requestPinAppWidget(provider, null, null);
            }
        }
        resultado.put("suportado", suportado);
        resultado.put("solicitado", solicitado);
        call.resolve(resultado);
    }
}
