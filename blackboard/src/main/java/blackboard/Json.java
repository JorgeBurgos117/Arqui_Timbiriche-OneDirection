package blackboard;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON mínimo hecho a mano (sin librerías). Soporta objetos (Map), arreglos (List),
 * cadenas, números enteros, booleanos y null; es lo que necesitan las Entradas del Blackboard.
 */
public final class Json {

    private Json() {
    }

    public static String escribir(Object valor) {
        StringBuilder sb = new StringBuilder();
        escribir(sb, valor);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> leerObjeto(String texto) {
        Object valor = leer(texto);
        if (!(valor instanceof Map)) {
            throw new IllegalArgumentException("Se esperaba un objeto JSON");
        }
        return (Map<String, Object>) valor;
    }

    public static Object leer(String texto) {
        if (texto == null) {
            throw new IllegalArgumentException("JSON nulo");
        }
        Lector lector = new Lector(texto);
        Object valor = lector.valor();
        lector.espacios();
        if (lector.pos != texto.length()) {
            throw new IllegalArgumentException("Sobran caracteres en la posición " + lector.pos);
        }
        return valor;
    }

    // ===== lectura tipada de los campos =====

    public static String texto(Map<String, Object> obj, String campo) {
        Object v = obj.get(campo);
        return v == null ? null : v.toString();
    }

    public static int entero(Map<String, Object> obj, String campo) {
        Object v = obj.get(campo);
        return v instanceof Number n ? n.intValue() : 0;
    }

    public static long largo(Map<String, Object> obj, String campo) {
        Object v = obj.get(campo);
        return v instanceof Number n ? n.longValue() : 0L;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> objeto(Map<String, Object> obj, String campo) {
        Object v = obj.get(campo);
        return v instanceof Map ? (Map<String, Object>) v : null;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> lista(Map<String, Object> obj, String campo) {
        Object v = obj.get(campo);
        return v instanceof List ? (List<Object>) v : List.of();
    }

    // ===== escritura =====

    private static void escribir(StringBuilder sb, Object v) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof String s) {
            cadena(sb, s);
        } else if (v instanceof Number || v instanceof Boolean) {
            sb.append(v);
        } else if (v instanceof Enum<?> e) {
            cadena(sb, e.name());
        } else if (v instanceof Map<?, ?> m) {
            sb.append('{');
            boolean primero = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!primero) {
                    sb.append(',');
                }
                primero = false;
                cadena(sb, String.valueOf(e.getKey()));
                sb.append(':');
                escribir(sb, e.getValue());
            }
            sb.append('}');
        } else if (v instanceof List<?> l) {
            sb.append('[');
            for (int i = 0; i < l.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                escribir(sb, l.get(i));
            }
            sb.append(']');
        } else {
            throw new IllegalArgumentException("Tipo no soportado en JSON: " + v.getClass());
        }
    }

    private static void cadena(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }

    // ===== lectura =====

    private static final class Lector {

        private final String t;
        private int pos;

        Lector(String t) {
            this.t = t;
        }

        Object valor() {
            espacios();
            if (pos >= t.length()) {
                throw error("JSON incompleto");
            }
            char c = t.charAt(pos);
            return switch (c) {
                case '{' -> objeto();
                case '[' -> arreglo();
                case '"' -> cadena();
                case 't' -> palabra("true", Boolean.TRUE);
                case 'f' -> palabra("false", Boolean.FALSE);
                case 'n' -> palabra("null", null);
                default -> numero();
            };
        }

        private Map<String, Object> objeto() {
            Map<String, Object> m = new LinkedHashMap<>();
            pos++;
            espacios();
            if (actual() == '}') {
                pos++;
                return m;
            }
            while (true) {
                espacios();
                String clave = cadena();
                espacios();
                esperar(':');
                m.put(clave, valor());
                espacios();
                char c = siguiente();
                if (c == '}') {
                    return m;
                }
                if (c != ',') {
                    throw error("Se esperaba ',' o '}'");
                }
            }
        }

        private List<Object> arreglo() {
            List<Object> l = new ArrayList<>();
            pos++;
            espacios();
            if (actual() == ']') {
                pos++;
                return l;
            }
            while (true) {
                l.add(valor());
                espacios();
                char c = siguiente();
                if (c == ']') {
                    return l;
                }
                if (c != ',') {
                    throw error("Se esperaba ',' o ']'");
                }
            }
        }

        private String cadena() {
            esperar('"');
            StringBuilder sb = new StringBuilder();
            while (pos < t.length()) {
                char c = t.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                char e = siguiente();
                switch (e) {
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'u' -> {
                        if (pos + 4 > t.length()) {
                            throw error("Escape \\u incompleto");
                        }
                        sb.append((char) Integer.parseInt(t.substring(pos, pos + 4), 16));
                        pos += 4;
                    }
                    default -> sb.append(e);
                }
            }
            throw error("Cadena sin cerrar");
        }

        private Object numero() {
            int inicio = pos;
            while (pos < t.length() && "+-0123456789.eE".indexOf(t.charAt(pos)) >= 0) {
                pos++;
            }
            String crudo = t.substring(inicio, pos);
            try {
                return Long.parseLong(crudo);
            } catch (NumberFormatException e) {
                try {
                    return Double.parseDouble(crudo);
                } catch (NumberFormatException e2) {
                    throw error("Valor inválido: " + crudo);
                }
            }
        }

        private Object palabra(String palabra, Object valor) {
            if (!t.startsWith(palabra, pos)) {
                throw error("Valor inválido");
            }
            pos += palabra.length();
            return valor;
        }

        void espacios() {
            while (pos < t.length() && Character.isWhitespace(t.charAt(pos))) {
                pos++;
            }
        }

        private char actual() {
            if (pos >= t.length()) {
                throw error("JSON incompleto");
            }
            return t.charAt(pos);
        }

        private char siguiente() {
            char c = actual();
            pos++;
            return c;
        }

        private void esperar(char c) {
            if (siguiente() != c) {
                throw error("Se esperaba '" + c + "'");
            }
        }

        private IllegalArgumentException error(String mensaje) {
            return new IllegalArgumentException(mensaje + " (posición " + pos + ")");
        }
    }
}
