package edu.uts.inventario;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Usa centavos para el dinero y centésimas de punto porcentual para el descuento. */
public record CobroVenta(ClienteVenta cliente, MedioPago medio, long subtotalCentavos, int descuentoPuntos,
                         long recibidoCentavos, String referencia) {
    public CobroVenta {
        Objects.requireNonNull(cliente);
        Objects.requireNonNull(medio);
        referencia = referencia.strip();
        if (referencia.length() > 60 || referencia.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("La referencia debe tener hasta 60 caracteres.");
        long total = subtotalCentavos - calcularDescuento(subtotalCentavos, descuentoPuntos);
        if (medio == MedioPago.EFECTIVO) {
            if (recibidoCentavos < total) throw new IllegalArgumentException("El efectivo recibido es menor que el total.");
            if (!referencia.isEmpty()) throw new IllegalArgumentException("El pago en efectivo no requiere referencia.");
        } else if (recibidoCentavos != total) {
            throw new IllegalArgumentException("El importe registrado debe coincidir con el total.");
        }
    }

    static long calcularDescuento(long subtotal, int puntos) {
        if (subtotal < 0 || puntos < 0 || puntos > 10_000)
            throw new IllegalArgumentException("El descuento debe estar entre 0 y 100%.");
        return BigDecimal.valueOf(subtotal).multiply(BigDecimal.valueOf(puntos, 4))
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    public long descuentoCentavos() { return calcularDescuento(subtotalCentavos, descuentoPuntos); }
    public long totalCentavos() { return subtotalCentavos - descuentoCentavos(); }
    public long cambioCentavos() { return recibidoCentavos - totalCentavos(); }
    public String porcentaje() {
        return BigDecimal.valueOf(descuentoPuntos, 2).stripTrailingZeros().toPlainString().replace('.', ',') + "%";
    }

    static long leerCentavos(String texto, String campo) {
        String valor = texto.strip();
        if (!valor.matches("[0-9]+([,.][0-9]{1,2})?"))
            throw new IllegalArgumentException("Escribe " + campo + " sin separador de miles y con hasta dos decimales.");
        try {
            return new BigDecimal(valor.replace(',', '.')).movePointRight(2).longValueExact();
        } catch (ArithmeticException error) {
            throw new IllegalArgumentException("El valor de " + campo + " es demasiado alto.");
        }
    }
}
