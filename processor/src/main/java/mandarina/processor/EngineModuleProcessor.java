package mandarina.processor;

import mandarina.core.EngineModule;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Filer;
import javax.annotation.processing.Messager;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.annotation.processing.SupportedOptions;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.ElementFilter;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Genera un registro de módulos en tiempo de compilación.
 *
 * <p>Para cada clase anotada con {@link EngineModule} y con
 * {@code autoInstall = true} comprueba que sea pública y tenga un constructor
 * público sin argumentos, y emite código que la instancia con {@code new}. No
 * hay escaneo de classpath ni reflexión de descubrimiento en el arranque.
 *
 * <p>El paquete del registro se configura con
 * {@code -Amandarina.registryPackage=...}. Cada módulo de Gradle debe usar un
 * paquete distinto para que las clases generadas no colisionen.
 */
@SupportedAnnotationTypes("mandarina.core.EngineModule")
@SupportedOptions(EngineModuleProcessor.REGISTRY_PACKAGE)
public final class EngineModuleProcessor extends AbstractProcessor {

    public static final String REGISTRY_PACKAGE = "mandarina.registryPackage";
    public static final String DEFAULT_REGISTRY_PACKAGE = "mandarina.registry";

    private final Map<String, String> idOwners = new HashMap<>();
    private final Set<String> generatedPackages = new HashSet<>();

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        if (roundEnv.processingOver()) {
            return false;
        }

        String packageName = registryPackage();
        if (!isValidPackage(packageName)) {
            error("El paquete del registro no es válido: '" + packageName
                    + "'. Configúralo con -A" + REGISTRY_PACKAGE + "=...");
            return false;
        }

        Messager messager = processingEnv.getMessager();
        Filer filer = processingEnv.getFiler();
        List<TypeElement> autoModules = new ArrayList<>();

        for (Element element : roundEnv.getElementsAnnotatedWith(EngineModule.class)) {
            if (!(element instanceof TypeElement type)) {
                continue;
            }
            EngineModuleData data = read(type);
            if (data == null) {
                continue;
            }

            if (data.id().isBlank()) {
                error(type, "@EngineModule(id = ...) no puede estar vacío");
                continue;
            }
            String previous = idOwners.putIfAbsent(data.id(), type.getQualifiedName().toString());
            if (previous != null) {
                error(type, "El id '" + data.id() + "' ya lo usa " + previous
                        + "; los ids deben ser únicos");
                continue;
            }

            if (!data.autoInstall()) {
                continue;
            }

            if (!type.getModifiers().contains(Modifier.PUBLIC)) {
                error(type, "Un módulo con autoInstall = true debe ser public: " + type.getQualifiedName());
                continue;
            }
            if (type.getNestingKind() != NestingKind.TOP_LEVEL) {
                error(type, "Un módulo con autoInstall = true debe ser una clase de nivel superior: "
                        + type.getQualifiedName() + ". Marca autoInstall = false y instálalo a mano.");
                continue;
            }
            if (type.getKind() != ElementKind.CLASS
                    || type.getModifiers().contains(Modifier.ABSTRACT)) {
                error(type, "Solo una clase concreta puede auto-instalarse: " + type.getQualifiedName());
                continue;
            }
            if (!hasPublicNoArgConstructor(type)) {
                error(type, "El módulo " + type.getQualifiedName()
                        + " no tiene constructor público sin argumentos. Añádelo o marca autoInstall = false.");
                continue;
            }
            autoModules.add(type);
        }

        if (!autoModules.isEmpty() && generatedPackages.add(packageName)) {
            writeRegistry(packageName, autoModules, filer, messager);
        }
        return false;
    }

    private String registryPackage() {
        String configured = processingEnv.getOptions().get(REGISTRY_PACKAGE);
        return configured == null || configured.isBlank() ? DEFAULT_REGISTRY_PACKAGE : configured.trim();
    }

    private void writeRegistry(String packageName, List<TypeElement> modules,
                               Filer filer, Messager messager) {
        String className = packageName + ".MandarinaRegistry";
        StringBuilder body = new StringBuilder();
        for (TypeElement module : modules) {
            body.append("        engine.install(new ")
                    .append(module.getQualifiedName())
                    .append("());\n");
        }

        String source = """
                package %s;

                /** Registro generado por mandarina-processor. No editar a mano. */
                public final class MandarinaRegistry {

                    private MandarinaRegistry() {
                    }

                    /** Instala todas las piezas con autoInstall = true. */
                    public static void install(mandarina.core.Engine engine) {
                %s    }
                }
                """.formatted(packageName, body);

        try {
            JavaFileObject file = filer.createSourceFile(className, modules.toArray(Element[]::new));
            try (Writer writer = file.openWriter()) {
                writer.write(source);
            }
            messager.printMessage(Diagnostic.Kind.NOTE,
                    "Mandarina: registro generado con " + modules.size() + " módulo(s) en " + className);
        } catch (IOException e) {
            messager.printMessage(Diagnostic.Kind.ERROR,
                    "No se pudo generar " + className + ": " + e.getMessage());
        }
    }

    private EngineModuleData read(TypeElement type) {
        AnnotationMirror mirror = findAnnotation(type);
        if (mirror == null) {
            return null;
        }
        Map<String, AnnotationValue> values = new HashMap<>();
        processingEnv.getElementUtils().getElementValuesWithDefaults(mirror)
                .forEach((key, value) -> values.put(key.getSimpleName().toString(), value));

        String id = String.valueOf(values.get("id").getValue());
        boolean autoInstall = (Boolean) values.get("autoInstall").getValue();
        return new EngineModuleData(id, autoInstall);
    }

    private AnnotationMirror findAnnotation(TypeElement type) {
        for (AnnotationMirror mirror : type.getAnnotationMirrors()) {
            TypeElement annotation = (TypeElement) mirror.getAnnotationType().asElement();
            if (annotation.getQualifiedName().contentEquals(EngineModule.class.getCanonicalName())) {
                return mirror;
            }
        }
        return null;
    }

    private static boolean hasPublicNoArgConstructor(TypeElement type) {
        for (ExecutableElement constructor : ElementFilter.constructorsIn(type.getEnclosedElements())) {
            if (constructor.getParameters().isEmpty()
                    && constructor.getModifiers().contains(Modifier.PUBLIC)) {
                return true;
            }
        }
        return false;
    }

    private void error(String message) {
        processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR, message);
    }

    private void error(Element element, String message) {
        processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR, message, element);
    }

    private static boolean isValidPackage(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        for (String part : name.split("\\.", -1)) {
            if (part.isEmpty() || !Character.isJavaIdentifierStart(part.charAt(0))) {
                return false;
            }
            for (int i = 1; i < part.length(); i++) {
                if (!Character.isJavaIdentifierPart(part.charAt(i))) {
                    return false;
                }
            }
        }
        return true;
    }

    private record EngineModuleData(String id, boolean autoInstall) {
    }
}
