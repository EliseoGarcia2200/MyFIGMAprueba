package com.example.myfigmaprueba;

import android.content.Context;
import android.widget.ImageView;

import com.bumptech.glide.Glide;

import java.io.File;

public class FotoHelper {

    public static void mostrar(ImageView img, String ruta) {
        if (img == null) return;
        Context ctx = img.getContext();

        if (ruta == null || ruta.trim().isEmpty()) {
            img.setImageResource(android.R.drawable.ic_menu_gallery);
            return;
        }

        if (ruta.startsWith("drawable://")) {
            String nombre = ruta.replace("drawable://", "");
            int resId = ctx.getResources().getIdentifier(nombre, "drawable", ctx.getPackageName());
            if (resId != 0) {
                Glide.with(ctx).load(resId).centerCrop().into(img);
            } else {
                img.setImageResource(android.R.drawable.ic_menu_gallery);
            }
            return;
        }

        if (ruta.startsWith("http://") || ruta.startsWith("https://")) {
            Glide.with(ctx)
                    .load(ruta)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .centerCrop()
                    .into(img);
            return;
        }

        Glide.with(ctx)
                .load(new File(ruta))
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(img);
    }
}