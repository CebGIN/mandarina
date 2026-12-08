package mandarina.render;

import mandarina.math.Mat4;
import mandarina.math.Vec3;
import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryStack;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

/** Programa de shaders con caché de uniforms y errores legibles. */
public final class ShaderProgram implements AutoCloseable {

    private final int program;
    private final Map<String, Integer> uniforms = new HashMap<>();

    public ShaderProgram(String vertexSource, String fragmentSource) {
        int vertex = compile(GL20.GL_VERTEX_SHADER, vertexSource, "vertex");
        int fragment = compile(GL20.GL_FRAGMENT_SHADER, fragmentSource, "fragment");
        int linked = GL20.glCreateProgram();
        GL20.glAttachShader(linked, vertex);
        GL20.glAttachShader(linked, fragment);
        GL20.glLinkProgram(linked);
        if (GL20.glGetProgrami(linked, GL20.GL_LINK_STATUS) == 0) {
            String log = GL20.glGetProgramInfoLog(linked);
            GL20.glDeleteProgram(linked);
            GL20.glDeleteShader(vertex);
            GL20.glDeleteShader(fragment);
            throw new GlException("No se pudo enlazar el programa de shaders:\n" + log);
        }
        GL20.glDetachShader(linked, vertex);
        GL20.glDetachShader(linked, fragment);
        GL20.glDeleteShader(vertex);
        GL20.glDeleteShader(fragment);
        this.program = linked;
    }

    public void use() {
        GL20.glUseProgram(program);
    }

    public void set(String name, Mat4 matrix) {
        int location = location(name);
        if (location < 0) {
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer buffer = stack.mallocFloat(16);
            buffer.put(matrix.toArray()).flip();
            GL20.glUniformMatrix4fv(location, false, buffer);
        }
    }

    public void set(String name, Vec3 vector) {
        int location = location(name);
        if (location >= 0) {
            GL20.glUniform3f(location, vector.x(), vector.y(), vector.z());
        }
    }

    public void set(String name, float value) {
        int location = location(name);
        if (location >= 0) {
            GL20.glUniform1f(location, value);
        }
    }

    public void set2f(String name, float x, float y) {
        int location = location(name);
        if (location >= 0) {
            GL20.glUniform2f(location, x, y);
        }
    }

    public void set(String name, int value) {
        int location = location(name);
        if (location >= 0) {
            GL20.glUniform1i(location, value);
        }
    }

    private int location(String name) {
        return uniforms.computeIfAbsent(name, key -> GL20.glGetUniformLocation(program, key));
    }

    private static int compile(int type, String source, String label) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new GlException("No se pudo compilar el shader " + label + ":\n" + log);
        }
        return shader;
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
    }
}
