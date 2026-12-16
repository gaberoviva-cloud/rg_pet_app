package br.com.gaberoviva.rgpet;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.widget.RemoteViews;

import java.io.File;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Widget de tela inicial com o estado das vacinas essenciais.
 * Os dados vêm do app (plugin WidgetVacinas) via SharedPreferences;
 * a contagem de dias é recalculada aqui a cada atualização do
 * sistema, para não congelar se o app ficar fechado.
 */
public class VacinasWidgetProvider extends AppWidgetProvider {

    public static final String PREFS = "rgpet_widget";
    public static final String KEY_PET_NOME = "petNome";
    public static final String KEY_ESTADO = "estado";
    public static final String KEY_VACINA_NOME = "vacinaNome";
    public static final String KEY_TITULO = "titulo";
    public static final String KEY_DETALHE = "detalhe";
    public static final String KEY_PROXIMA_EPOCH = "proximaEpoch";
    public static final String KEY_FOTO_ARQUIVO = "fotoArquivo";
    public static final String FOTO_NOME = "widget_pet.jpg";

    private static final long DIA_MS = 86400000L;
    private static final int JANELA_DIAS = 45;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            atualizarWidget(context, manager, id);
        }
    }

    public static void atualizarTodos(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName provider = new ComponentName(context, VacinasWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(provider);
        for (int id : ids) {
            atualizarWidget(context, manager, id);
        }
    }

    private static long inicioDoDia(long epoch) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(epoch);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private static void atualizarWidget(Context context, AppWidgetManager manager, int appWidgetId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String petNome = prefs.getString(KEY_PET_NOME, "");
        String estado = prefs.getString(KEY_ESTADO, "sem-pet");
        String vacinaNome = prefs.getString(KEY_VACINA_NOME, "");
        String titulo = prefs.getString(KEY_TITULO, "RG do Pet");
        String detalhe = prefs.getString(KEY_DETALHE, "Abra o app para cadastrar seu pet");
        long proximaEpoch = prefs.getLong(KEY_PROXIMA_EPOCH, 0L);

        if (petNome == null || petNome.isEmpty()) {
            estado = "sem-pet";
            titulo = "RG do Pet";
            detalhe = "Abra o app para cadastrar seu pet";
        } else if (proximaEpoch > 0 && !"sem-registro".equals(estado) && !"sem-pet".equals(estado)) {
            // Recalcula a partir da data gravada: o estado pode ter
            // mudado desde a última abertura do app.
            long dias = Math.round((inicioDoDia(proximaEpoch) - inicioDoDia(System.currentTimeMillis())) / (double) DIA_MS);
            String data = new SimpleDateFormat("dd/MM/yyyy", new Locale("pt", "BR"))
                    .format(new Date(proximaEpoch));
            String vacina = (vacinaNome == null || vacinaNome.isEmpty()) ? "Vacina" : vacinaNome;
            if (dias < 0) {
                long atraso = Math.abs(dias);
                estado = "atrasada";
                titulo = "Vacina atrasada";
                detalhe = vacina + " · venceu há " + atraso + (atraso == 1 ? " dia" : " dias") + " · " + data;
            } else if (dias <= JANELA_DIAS) {
                estado = "vencendo";
                if (!"Próxima dose chegando".equals(titulo)) {
                    titulo = "Vacina vencendo";
                }
                String quando = dias == 0 ? "hoje" : "em " + dias + (dias == 1 ? " dia" : " dias");
                detalhe = vacina + " · " + quando + " · " + data;
            } else {
                estado = "ok";
                titulo = "Tudo em dia";
                detalhe = "Próxima: " + vacina + " · " + data;
            }
        }

        int fundo;
        if ("ok".equals(estado)) {
            fundo = R.drawable.widget_bg_ok;
        } else if ("vencendo".equals(estado)) {
            fundo = R.drawable.widget_bg_vencendo;
        } else if ("atrasada".equals(estado)) {
            fundo = R.drawable.widget_bg_atrasada;
        } else {
            fundo = R.drawable.widget_bg_neutro;
        }

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_vacinas);
        views.setInt(R.id.widget_root, "setBackgroundResource", fundo);
        views.setTextViewText(R.id.widget_pet_nome,
                (petNome == null || petNome.isEmpty() ? "🐾 Meu pet" : "🐾 " + petNome) + " · vacinas");
        views.setTextViewText(R.id.widget_titulo, titulo);
        views.setTextViewText(R.id.widget_detalhe, detalhe);

        Bitmap foto = carregarFotoCircular(context, prefs.getString(KEY_FOTO_ARQUIVO, ""));
        if (foto != null) {
            views.setImageViewBitmap(R.id.widget_foto, foto);
            views.setViewVisibility(R.id.widget_foto, View.VISIBLE);
            views.setViewVisibility(R.id.widget_pata, View.GONE);
        } else {
            views.setViewVisibility(R.id.widget_foto, View.GONE);
            views.setViewVisibility(R.id.widget_pata, View.VISIBLE);
        }

        Intent abrirApp = new Intent(context, MainActivity.class);
        abrirApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(
                context, appWidgetId, abrirApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pending);

        manager.updateAppWidget(appWidgetId, views);
    }

    /* Foto redonda no canto superior direito; bitmap pequeno (192px)
       para não estourar o limite de memória do RemoteViews. */
    private static Bitmap carregarFotoCircular(Context context, String nomeArquivo) {
        try {
            if (nomeArquivo == null || nomeArquivo.isEmpty()) return null;
            File arquivo = new File(context.getFilesDir(), nomeArquivo);
            if (!arquivo.exists()) return null;
            Bitmap original = BitmapFactory.decodeFile(arquivo.getAbsolutePath());
            if (original == null) return null;
            int lado = Math.min(original.getWidth(), original.getHeight());
            Bitmap quadrada = Bitmap.createBitmap(original,
                    (original.getWidth() - lado) / 2, (original.getHeight() - lado) / 2, lado, lado);
            Bitmap reduzida = Bitmap.createScaledBitmap(quadrada, 192, 192, true);
            Bitmap circular = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(circular);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new BitmapShader(reduzida, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            canvas.drawCircle(96f, 96f, 94f, paint);
            Paint borda = new Paint(Paint.ANTI_ALIAS_FLAG);
            borda.setStyle(Paint.Style.STROKE);
            borda.setStrokeWidth(5f);
            borda.setColor(0xE6FFFFFF);
            canvas.drawCircle(96f, 96f, 92f, borda);
            return circular;
        } catch (Exception e) {
            return null;
        }
    }
}
