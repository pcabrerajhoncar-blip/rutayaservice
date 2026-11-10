package com.rutaya.service.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeguridadTest {

    @Test
    void contrasenaCorrectaEIncorrecta() {
        String h = PasswordHasher.hash("miClave123");
        assertTrue(PasswordHasher.verificar("miClave123", h));
        assertFalse(PasswordHasher.verificar("otra", h));
        assertNotEquals(h, PasswordHasher.hash("miClave123")); // la sal cambia el hash
    }

    @Test
    void tokenValidoVencidoYAlterado() {
        JwtService j = new JwtService("secreto-de-prueba-123456", 100);
        String t = j.crear("u-1", 1000);
        assertEquals("u-1", j.validar(t, 1050));
        assertNull(j.validar(t, 1200));
        assertNull(j.validar(t.substring(0, t.length() - 2) + "xx", 1050));
        assertNull(new JwtService("otro-secreto-1234567", 100).validar(t, 1050));
    }

    @Test
    void distanciaEntreDosPuntosDeChiclayo() {
        double d = GeoUtil.distanciaM(-6.744477, -79.841786, -6.753506, -79.850855);
        assertTrue(d > 1300 && d < 1500);
    }

    @Test
    void bloqueaTrasVariosFallos() {
        LoginThrottle t = new LoginThrottle(3, 1000);
        t.falla("a", 0);
        t.falla("a", 10);
        assertFalse(t.bloqueado("a", 20));
        t.falla("a", 30);
        assertTrue(t.bloqueado("a", 40));
        assertFalse(t.bloqueado("a", 5000));
    }
}
