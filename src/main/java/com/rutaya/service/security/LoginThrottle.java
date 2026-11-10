package com.rutaya.service.security;

import java.util.concurrent.ConcurrentHashMap;

/** Frena los intentos de adivinar contraseñas: máximo N fallos por correo dentro de una ventana de tiempo. */
public final class LoginThrottle {

    private record Registro(int fallos, long desdeMs) {
    }

    private final int maxFallos;
    private final long ventanaMs;
    private final ConcurrentHashMap<String, Registro> registros = new ConcurrentHashMap<>();

    public LoginThrottle(int maxFallos, long ventanaMs) {
        this.maxFallos = maxFallos;
        this.ventanaMs = ventanaMs;
    }

    public boolean bloqueado(String clave) {
        return bloqueado(clave, System.currentTimeMillis());
    }

    boolean bloqueado(String clave, long ahora) {
        Registro r = registros.get(clave);
        if (r == null) {
            return false;
        }
        if (ahora - r.desdeMs() > ventanaMs) {
            registros.remove(clave);
            return false;
        }
        return r.fallos() >= maxFallos;
    }

    public void falla(String clave) {
        falla(clave, System.currentTimeMillis());
    }

    void falla(String clave, long ahora) {
        registros.merge(clave, new Registro(1, ahora), (viejo, nuevo) ->
                ahora - viejo.desdeMs() > ventanaMs ? nuevo : new Registro(viejo.fallos() + 1, viejo.desdeMs()));
    }

    public void exito(String clave) {
        registros.remove(clave);
    }
}
