package com.unirental.controller;

import com.unirental.model.Mobil;
import com.unirental.model.RentalService;
import com.unirental.model.Sewa;
import com.unirental.model.ValidasiException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Utilitas serialisasi dan parsing JSON ringan tanpa library eksternal.
 */
public final class JsonUtil {
    private JsonUtil() {
    }

    // ---------------- Serialize ----------------
    public static String toJson(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String s) {
            return quote(s);
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof Mobil m) {
            return toJson(mobilToMap(m));
        }
        if (value instanceof Sewa s) {
            return toJson(sewaToMap(s));
        }
        if (value instanceof RentalService.RingkasanHarian r) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("tanggal", r.tanggal());
            map.put("jumlah", r.jumlah());
            map.put("pendapatan", r.pendapatan());
            map.put("biaya", r.biaya());
            map.put("laba", r.laba());
            return toJson(map);
        }
        if (value instanceof Map<?, ?> map) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append(quote(String.valueOf(e.getKey()))).append(':').append(toJson(e.getValue()));
            }
            sb.append('}');
            return sb.toString();
        }
        if (value instanceof Collection<?> col) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : col) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append(toJson(item));
            }
            sb.append(']');
            return sb.toString();
        }
        return quote(value.toString());
    }

    public static Map<String, Object> mobilToMap(Mobil m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("plat", m.getPlat());
        map.put("nama", m.getNama());
        map.put("tipe", m.getTipe());
        map.put("tarif", m.getTarif());
        map.put("biaya", m.getBiaya());
        map.put("status", m.getStatus());
        return map;
    }

    public static Map<String, Object> sewaToMap(Sewa s) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", s.getId());
        map.put("waktu", s.getWaktu());
        map.put("pelanggan", s.getPelanggan());
        map.put("plat", s.getPlat());
        map.put("mobil", s.getMobil());
        map.put("hari", s.getHari());
        map.put("subtotal", s.getSubtotal());
        map.put("diskon", s.getDiskon());
        map.put("total", s.getTotal());
        map.put("biaya", s.getBiaya());
        map.put("metode", s.getMetode());
        map.put("status", s.getStatus());
        return map;
    }

    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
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
        return sb.toString();
    }

    // ---------------- Parse ----------------
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) {
        Object parsed = parse(json);
        if (!(parsed instanceof Map<?, ?>)) {
            throw new ValidasiException("Data harus berupa objek JSON");
        }
        return (Map<String, Object>) parsed;
    }

    public static Object parse(String json) {
        if (json == null) {
            throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
        }
        Parser p = new Parser(json);
        Object val = p.readValue();
        p.skipWhitespace();
        if (p.hasMore()) {
            throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
        }
        return val;
    }

    private static final class Parser {
        private final String s;
        private int pos = 0;

        Parser(String s) {
            this.s = s;
        }

        boolean hasMore() {
            return pos < s.length();
        }

        void skipWhitespace() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
                pos++;
            }
        }

        Object readValue() {
            skipWhitespace();
            if (!hasMore()) {
                throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
            }
            char c = s.charAt(pos);
            return switch (c) {
                case '{' -> readObject();
                case '[' -> readArray();
                case '"' -> readString();
                case 't', 'f' -> readBoolean();
                case 'n' -> readNull();
                default -> {
                    if (c == '-' || Character.isDigit(c)) {
                        yield readNumber();
                    }
                    throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
                }
            };
        }

        Map<String, Object> readObject() {
            pos++; // '{'
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (pos < s.length() && s.charAt(pos) == '}') {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (pos >= s.length() || s.charAt(pos) != '"') {
                    throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
                }
                String key = readString();
                skipWhitespace();
                expect(':');
                Object val = readValue();
                map.put(key, val);
                skipWhitespace();
                if (pos < s.length() && s.charAt(pos) == ',') {
                    pos++;
                } else if (pos < s.length() && s.charAt(pos) == '}') {
                    pos++;
                    return map;
                } else {
                    throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
                }
            }
        }

        List<Object> readArray() {
            pos++; // '['
            List<Object> list = new ArrayList<>();
            skipWhitespace();
            if (pos < s.length() && s.charAt(pos) == ']') {
                pos++;
                return list;
            }
            while (true) {
                list.add(readValue());
                skipWhitespace();
                if (pos < s.length() && s.charAt(pos) == ',') {
                    pos++;
                } else if (pos < s.length() && s.charAt(pos) == ']') {
                    pos++;
                    return list;
                } else {
                    throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
                }
            }
        }

        String readString() {
            pos++; // '"'
            StringBuilder sb = new StringBuilder();
            while (pos < s.length()) {
                char c = s.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (pos >= s.length()) {
                        throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
                    }
                    char esc = s.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > s.length()) {
                                throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
                            }
                            String hex = s.substring(pos, pos + 4);
                            pos += 4;
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                            } catch (NumberFormatException e) {
                                throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
                            }
                        }
                        default -> throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
        }

        Boolean readBoolean() {
            if (s.startsWith("true", pos)) {
                pos += 4;
                return Boolean.TRUE;
            }
            if (s.startsWith("false", pos)) {
                pos += 5;
                return Boolean.FALSE;
            }
            throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
        }

        Object readNull() {
            if (s.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
        }

        Number readNumber() {
            int start = pos;
            if (s.charAt(pos) == '-') {
                pos++;
            }
            while (pos < s.length() && Character.isDigit(s.charAt(pos))) {
                pos++;
            }
            boolean isFloat = false;
            if (pos < s.length() && s.charAt(pos) == '.') {
                isFloat = true;
                pos++;
                while (pos < s.length() && Character.isDigit(s.charAt(pos))) {
                    pos++;
                }
            }
            if (pos < s.length() && (s.charAt(pos) == 'e' || s.charAt(pos) == 'E')) {
                isFloat = true;
                pos++;
                if (pos < s.length() && (s.charAt(pos) == '+' || s.charAt(pos) == '-')) {
                    pos++;
                }
                while (pos < s.length() && Character.isDigit(s.charAt(pos))) {
                    pos++;
                }
            }
            String numStr = s.substring(start, pos);
            try {
                if (isFloat) {
                    return Double.parseDouble(numStr);
                }
                long l = Long.parseLong(numStr);
                if (l >= Integer.MIN_VALUE && l <= Integer.MAX_VALUE) {
                    return (int) l;
                }
                return l;
            } catch (NumberFormatException e) {
                throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
            }
        }

        void expect(char expected) {
            if (pos >= s.length() || s.charAt(pos) != expected) {
                throw new ValidasiException("Data yang dikirim bukan JSON yang valid");
            }
            pos++;
        }
    }
}
