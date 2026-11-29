package com.example.myfigmaprueba;

import android.content.Context;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NoConnectionError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.TimeoutError;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Cliente HTTP con Volley (patrón Singleton).
 * Realiza peticiones GET y POST hacia la API REST y maneja errores de red/JSON.
 */
public class ApiVolleyClient {

    private static final String URL_GET_PRODUCTOS = "https://dummyjson.com/products/category/groceries?limit=5";
    private static final String URL_POST_PRODUCTO = "https://dummyjson.com/products/add";

    private static ApiVolleyClient instancia;
    private final RequestQueue cola;

    public interface CallbackProductos {
        void onExito(List<Publicacion> productos);
        void onError(String mensaje);
    }

    public interface CallbackSync {
        void onExito(int idRemoto);
        void onError(String mensaje);
    }

    private ApiVolleyClient(Context context) {
        cola = Volley.newRequestQueue(context.getApplicationContext());
    }

    public static synchronized ApiVolleyClient obtener(Context context) {
        if (instancia == null) {
            instancia = new ApiVolleyClient(context);
        }
        return instancia;
    }

    /** Petición GET: descarga productos remotos en JSON (incluyendo su imagen) y los convierte a Publicacion. */
    public void descargarProductosWeb(long panaderiaId, CallbackProductos callback) {
        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.GET,
                URL_GET_PRODUCTOS,
                null,
                response -> {
                    try {
                        JSONArray array = response.optJSONArray("products");
                        if (array == null || array.length() == 0) {
                            callback.onError("El servidor devolvió un catálogo vacío.");
                            return;
                        }
                        List<Publicacion> lista = new ArrayList<>();
                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            String nombre = obj.optString("title", "Producto Web");
                            double precio = obj.optDouble("price", 20.0);
                            String detalles = obj.optString("description", "Sincronizado desde API REST");
                            int stock = Math.max(1, obj.optInt("stock", 5));
                            String urlImagen = obj.optString("thumbnail", null);
                            lista.add(new Publicacion(0, panaderiaId, nombre, precio, detalles, stock, false, urlImagen));
                        }
                        callback.onExito(lista);
                    } catch (JSONException e) {
                        callback.onError("Error al leer el JSON del servidor.");
                    }
                },
                error -> callback.onError(traducirError(error))
        );

        req.setRetryPolicy(new DefaultRetryPolicy(
                8000, DefaultRetryPolicy.DEFAULT_MAX_RETRIES, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        cola.add(req);
    }

    /** Petición POST: envía una publicación local en formato JSON al servicio web. */
    public void enviarPublicacionWeb(Publicacion p, CallbackSync callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("title", p.nombre);
            body.put("price", p.precio);
            body.put("description", p.detalles);
            body.put("stock", p.cantidad);
        } catch (JSONException e) {
            callback.onError("No se pudo construir el JSON de envío.");
            return;
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.POST,
                URL_POST_PRODUCTO,
                body,
                response -> {
                    int idRemoto = response.optInt("id", -1);
                    if (idRemoto == -1) {
                        callback.onError("Respuesta inválida del servidor.");
                    } else {
                        callback.onExito(idRemoto);
                    }
                },
                error -> callback.onError(traducirError(error))
        );

        req.setRetryPolicy(new DefaultRetryPolicy(
                8000, DefaultRetryPolicy.DEFAULT_MAX_RETRIES, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        cola.add(req);
    }

    private String traducirError(VolleyError error) {
        if (error instanceof NoConnectionError) {
            return "Sin conexión a internet. Mostrando datos locales de SQLite.";
        }
        if (error instanceof TimeoutError) {
            return "Tiempo de espera agotado al conectar con el servidor.";
        }
        if (error.networkResponse != null) {
            return "Error del servidor (HTTP " + error.networkResponse.statusCode + ").";
        }
        return "No se pudo completar la petición web.";
    }
}