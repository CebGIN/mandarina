package mandarina.render;

import mandarina.math.Vec3;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Carga mallas en formato Wavefront OBJ.
 *
 * <p>Subconjunto soportado: {@code v}, {@code vt}, {@code vn} y {@code f}.
 * Las caras de más de tres vértices se triangulan en abanico, se admiten
 * índices negativos y se deduplican vértices por la terna
 * {@code (posición, UV, normal)}. Si falta una normal se calcula acumulando
 * las normales de las caras que usan esa posición; si falta una UV se usa
 * {@code (0, 0)}.
 *
 * <p>No interpreta materiales ({@code usemtl}) ni grupos: un OBJ produce una
 * sola {@link MeshData} y la textura se pasa explícitamente al crear el
 * {@link Model}. Las líneas desconocidas se ignoran.
 */
public final class ObjLoader {

    private ObjLoader() {
    }

    /** Carga desde un stream; el stream se cierra al terminar. */
    public static MeshData load(InputStream input) {
        Objects.requireNonNull(input, "input");
        try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            return load(reader);
        } catch (IOException e) {
            throw new AssetException("No se pudo leer el OBJ: " + e.getMessage(), e);
        }
    }

    /** Carga desde un reader; el reader no se cierra. */
    public static MeshData load(Reader input) {
        Objects.requireNonNull(input, "input");
        BufferedReader reader = input instanceof BufferedReader buffered
                ? buffered
                : new BufferedReader(input);

        List<Vec3> positions = new ArrayList<>();
        List<Vec3> uvs = new ArrayList<>();       // u, v, 0
        List<Vec3> normals = new ArrayList<>();
        List<Face> faces = new ArrayList<>();

        int lineNumber = 0;
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                int comment = line.indexOf('#');
                if (comment >= 0) {
                    line = line.substring(0, comment);
                }
                line = line.strip();
                if (line.isEmpty()) {
                    continue;
                }

                String[] parts = line.split("\\s+");
                switch (parts[0]) {
                    case "v" -> positions.add(new Vec3(
                            parseFloat(parts, 1, lineNumber, "v"),
                            parseFloat(parts, 2, lineNumber, "v"),
                            parseFloat(parts, 3, lineNumber, "v")));
                    case "vt" -> uvs.add(new Vec3(
                            parseFloat(parts, 1, lineNumber, "vt"),
                            parts.length > 2 ? parseFloat(parts, 2, lineNumber, "vt") : 0f,
                            0f));
                    case "vn" -> normals.add(new Vec3(
                            parseFloat(parts, 1, lineNumber, "vn"),
                            parseFloat(parts, 2, lineNumber, "vn"),
                            parseFloat(parts, 3, lineNumber, "vn")));
                    case "f" -> faces.add(parseFace(parts, lineNumber,
                            positions.size(), uvs.size(), normals.size()));
                    default -> {
                        // o, g, s, usemtl, mtllib y otras directivas no afectan a la geometría.
                    }
                }
            }
        } catch (IOException e) {
            throw new AssetException("No se pudo leer el OBJ en la línea " + lineNumber + ": "
                    + e.getMessage(), e);
        }

        if (positions.isEmpty()) {
            throw new AssetException("El OBJ no tiene vértices ('v')");
        }
        if (faces.isEmpty()) {
            throw new AssetException("El OBJ no tiene caras ('f')");
        }

        Vec3[] accumulated = new Vec3[positions.size()];
        Arrays.fill(accumulated, Vec3.ZERO);
        for (Face face : faces) {
            Vec3 faceNormal = faceNormal(face, positions);
            for (VertexRef ref : face.vertices) {
                if (ref.normal < 0) {
                    accumulated[ref.position] = accumulated[ref.position].add(faceNormal);
                }
            }
        }

        List<Float> vertexData = new ArrayList<>();
        List<Integer> indexData = new ArrayList<>();
        Map<VertexKey, Integer> vertexIndex = new LinkedHashMap<>();
        boolean hasTexCoords = false;

        for (Face face : faces) {
            int[] corners = new int[face.vertices.size()];
            for (int i = 0; i < face.vertices.size(); i++) {
                VertexRef ref = face.vertices.get(i);
                Vec3 position = positions.get(ref.position);
                Vec3 normal;
                int normalKey;
                if (ref.normal >= 0) {
                    normal = normals.get(ref.normal).normalize();
                    if (normal.lengthSquared() < 1e-12f) {
                        normal = Vec3.UP;
                    }
                    normalKey = ref.normal;
                } else {
                    normal = accumulated[ref.position].normalize();
                    if (normal.lengthSquared() < 1e-12f) {
                        normal = Vec3.UP;
                    }
                    // Clave distinta de cualquier índice de normal explícito.
                    normalKey = -1 - ref.position;
                }

                float u = 0;
                float v = 0;
                if (ref.uv >= 0) {
                    Vec3 uv = uvs.get(ref.uv);
                    u = uv.x();
                    v = uv.y();
                    hasTexCoords = true;
                }

                VertexKey key = new VertexKey(ref.position, ref.uv, normalKey);
                Integer existing = vertexIndex.get(key);
                if (existing == null) {
                    existing = vertexData.size() / MeshData.VERTEX_FLOATS;
                    vertexIndex.put(key, existing);
                    vertexData.add(position.x());
                    vertexData.add(position.y());
                    vertexData.add(position.z());
                    vertexData.add(normal.x());
                    vertexData.add(normal.y());
                    vertexData.add(normal.z());
                    vertexData.add(u);
                    vertexData.add(v);
                }
                corners[i] = existing;
            }

            for (int i = 1; i + 1 < corners.length; i++) {
                indexData.add(corners[0]);
                indexData.add(corners[i]);
                indexData.add(corners[i + 1]);
            }
        }

        float[] vertices = new float[vertexData.size()];
        for (int i = 0; i < vertices.length; i++) {
            vertices[i] = vertexData.get(i);
        }
        int[] indices = new int[indexData.size()];
        for (int i = 0; i < indices.length; i++) {
            indices[i] = indexData.get(i);
        }

        return new MeshData(vertices, indices, hasTexCoords);
    }

    /** Carga desde un texto, útil para tests y ejemplos embebidos. */
    public static MeshData loadText(String obj) {
        return load(new StringReader(Objects.requireNonNull(obj, "obj")));
    }

    private static Face parseFace(String[] parts, int line, int positionCount, int uvCount, int normalCount) {
        if (parts.length < 4) {
            throw new AssetException("Línea " + line + ": una cara ('f') necesita al menos 3 vértices");
        }
        List<VertexRef> refs = new ArrayList<>(parts.length - 1);
        for (int i = 1; i < parts.length; i++) {
            refs.add(parseVertexRef(parts[i], line, positionCount, uvCount, normalCount));
        }
        return new Face(refs, line);
    }

    private static VertexRef parseVertexRef(String token, int line,
                                            int positionCount, int uvCount, int normalCount) {
        String[] pieces = token.split("/", -1);
        if (pieces.length == 0 || pieces[0].isEmpty()) {
            throw new AssetException("Línea " + line + ": vértice de cara vacío en '" + token + "'");
        }
        if (pieces.length > 3) {
            throw new AssetException("Línea " + line + ": formato de cara inválido '" + token + "'");
        }
        int position = parseIndex(pieces[0], positionCount, line, "posición");
        int uv = pieces.length > 1 && !pieces[1].isEmpty()
                ? parseIndex(pieces[1], uvCount, line, "UV")
                : -1;
        int normal = pieces.length > 2 && !pieces[2].isEmpty()
                ? parseIndex(pieces[2], normalCount, line, "normal")
                : -1;
        return new VertexRef(position, uv, normal);
    }

    private static int parseIndex(String text, int count, int line, String kind) {
        int value;
        try {
            value = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new AssetException("Línea " + line + ": índice de " + kind + " inválido '" + text + "'");
        }
        if (value == 0) {
            throw new AssetException("Línea " + line + ": los índices OBJ empiezan en 1, no en 0");
        }
        int index = value > 0 ? value - 1 : count + value;
        if (index < 0 || index >= count) {
            throw new AssetException("Línea " + line + ": índice de " + kind + " " + value
                    + " fuera de rango (hay " + count + ")");
        }
        return index;
    }

    private static float parseFloat(String[] parts, int index, int line, String keyword) {
        if (index >= parts.length) {
            throw new AssetException("Línea " + line + ": a '" + keyword + "' le faltan componentes");
        }
        try {
            float value = Float.parseFloat(parts[index]);
            if (!Float.isFinite(value)) {
                throw new AssetException("Línea " + line + ": número no finito en '" + keyword + "'");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new AssetException("Línea " + line + ": número inválido en '" + keyword
                    + "': '" + parts[index] + "'");
        }
    }

    private static Vec3 faceNormal(Face face, List<Vec3> positions) {
        Vec3 first = positions.get(face.vertices.get(0).position);
        for (int i = 1; i + 1 < face.vertices.size(); i++) {
            Vec3 second = positions.get(face.vertices.get(i).position);
            Vec3 third = positions.get(face.vertices.get(i + 1).position);
            Vec3 normal = second.sub(first).cross(third.sub(first));
            if (normal.lengthSquared() > 1e-12f) {
                return normal.normalize();
            }
        }
        return Vec3.UP;
    }

    private record VertexRef(int position, int uv, int normal) {
    }

    private record Face(List<VertexRef> vertices, int line) {
    }

    private record VertexKey(int position, int uv, int normal) {
    }
}
