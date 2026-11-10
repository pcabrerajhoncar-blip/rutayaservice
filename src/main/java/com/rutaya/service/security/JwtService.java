package com.rutaya.service.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * Token de sesión firmado (formato JWT HS256) hecho solo con el JDK.
 * Contiene el id del usuario y la fecha de expiración; nadie puede alterarlo sin conocer el secreto.
 */
public final class JwtService {

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();
    private static final String CABECERA = B64.encodeToString(
            "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] secreto;
    private final long duracionSegundos;

    public JwtService(String secreto, long duracionSegundos) {
        if (secreto == null || secreto.length() < 16) {
            throw new IllegalArgumentException("El secreto JWT debe tener al menos 16 caracteres.");
        }
        this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
        this.duracionSegundos = duracionSegundos;
    }

    public String crear(String usuarioId) {
        return crear(usuarioId, System.currentTimeMillis() / 1000);
    }

    String crear(String usuarioId, long ahoraSegundos) {
        String cuerpo = "{\"sub\":\"" + usuarioId + "\",\"exp\":" + (ahoraSegundos + duracionSegundos) + "}";
        String sinFirma = CABECERA + "." + B64.encodeToString(cuerpo.getBytes(StandardCharsets.UTF_8));
        return sinFirma + "." + firmar(sinFirma);
    }

    /** Devuelve el id del usuario si el token es válido y no venció; si no, null. */
    public String validar(String token) {
        return validar(token, System.currentTimeMillis() / 1000);
    }

    String validar(String token, long ahoraSegundos) {
        if (token == null) {
            return null;
        }
        String[] p = token.split("\\.");
        if (p.length != 3 || !p[0].equals(CABECERA)) {
            return null;
        }
        String esperada = firmar(p[0] + "." + p[1]);
        if (!MessageDigest.isEqual(esperada.getBytes(StandardCharsets.UTF_8), p[2].getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        try {
            String cuerpo = new String(B64D.decode(p[1]), StandardCharsets.UTF_8);
            String sub = valor(cuerpo, "\"sub\":\"", "\"");
            String exp = valor(cuerpo, "\"exp\":", "}");
            if (sub == null || exp == null || Long.parseLong(exp) < ahoraSegundos) {
                return null;
            }
            return sub;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String valor(String texto, String inicio, String fin) {
        int i = texto.indexOf(inicio);
        if (i < 0) {
            return null;
        }
        i += inicio.length();
        int j = texto.indexOf(fin, i);
        return j < 0 ? null : texto.substring(i, j);
    }

    private String firmar(String datos) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto, "HmacSHA256"));
            return B64.encodeToString(mac.doFinal(datos.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar el token.", e);
        }
    }
}
